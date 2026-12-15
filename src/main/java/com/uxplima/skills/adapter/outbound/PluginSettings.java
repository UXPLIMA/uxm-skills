package com.uxplima.skills.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;

import com.uxplima.skills.adapter.outbound.content.Settings;
import com.uxplima.skills.adapter.outbound.economy.EconomyOptions;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.AntiFarmSettings;
import com.uxplima.skills.domain.boost.BoostCalendar;
import com.uxplima.skills.domain.boost.Multipliers;
import com.uxplima.skills.domain.boost.PermissionMultiplier;
import com.uxplima.skills.domain.boost.ScheduledBoost;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.claim.ClaimSettings;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

public final class PluginSettings {

    public static final List<String> FEATURE_FILES = List.of("anti-farm", "economy");

    public static List<String> bringFeatureFilesUpToDate(Path folder, ClassLoader resources) {
        return FeatureFiles.bringUpToDate(folder, FEATURE_FILES, resources, OPERATOR_LISTS);
    }

    private final Path config;
    private final Path boosts;

    private volatile SkillsSettings current;

    private final List<Runnable> afterReload = new ArrayList<>();

    public PluginSettings(Path config, Path boosts) {
        this.config = Objects.requireNonNull(config, "config");
        this.boosts = Objects.requireNonNull(boosts, "boosts");
        this.current = read();
    }

    private static final String[] OPERATOR_LISTS = {
        "categories", "experience.per-skill", "specialisation.nodes", "economy.placeholder", "economy.bridges"
    };

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        HoconConfig config = HoconConfig.load(file);
        OptionalLong oldRefresh = takeMillisRefresh(config);
        boolean added = config.mergeDefaults("config.conf", resources, OPERATOR_LISTS);
        if (oldRefresh.isPresent()) {
            setRefreshSeconds(config, secondsOf(oldRefresh.getAsLong()));
            config.save();
            return true;
        }
        return added;
    }

    static OptionalLong takeMillisRefresh(HoconConfig config) {
        ConfigurationNode board = config.nodeAt("leaderboard");
        ConfigurationNode millis = board.node("refresh-ms");
        if (millis.virtual() || !board.node("refresh-seconds").virtual()) {
            return OptionalLong.empty();
        }
        long value = millis.getLong(120_000L);
        board.removeChild("refresh-ms");
        return OptionalLong.of(value);
    }

    static long secondsOf(long millis) {
        return Math.max(1L, (millis + 999L) / 1_000L);
    }

    private static void setRefreshSeconds(HoconConfig config, long seconds) {
        try {
            config.nodeAt("leaderboard", "refresh-seconds").set(seconds);
        } catch (SerializationException unwritable) {
            throw new IllegalStateException("cannot write leaderboard.refresh-seconds", unwritable);
        }
    }

    public SkillsSettings current() {
        return current;
    }

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        SkillsSettings read = read();
        this.current = read;
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private SkillsSettings read() {
        HoconConfig file = HoconConfig.load(config);
        FeatureFiles.readInto(
                file, Objects.requireNonNull(config.toAbsolutePath().getParent(), "folder"), FEATURE_FILES);
        HoconConfig boostFile = HoconConfig.load(boosts);
        return new SkillsSettings(
                language(file),
                storage(file),
                Settings.curve(file.nodeAt("curve")),
                categories(file),
                multipliers(file, boostFile),
                calendar(boostFile),
                antiFarm(file),
                new SeamClaims.Rates(
                        file.getDouble("claims.own", 1.0d),
                        file.getDouble("claims.others", 1.0d),
                        file.getDouble("claims.wilderness", 1.0d)),
                claimSettings(file),
                board(file),
                notifications(file),
                file.getList("level-up.actions", String.class),
                file.getList("capstone.actions", String.class),
                specialisation(file),
                death(file),
                activator(file),
                backups(file),
                file.getBoolean("experience.cancelled-events-pay", false),
                millis(file, "experience.movement-pulse-ms", 1000L),
                economy(file),
                file.getBoolean("editor.enabled", true),
                points(file),
                bar(file),
                millis(file, "placeholders.refresh-ms", 1000L),
                java.time.Duration.ofMillis(
                        Math.max(1000L, (long) (file.getDouble("editor.watch-seconds", 3) * 1000))));
    }

    private static ClaimSettings claimSettings(HoconConfig file) {
        return new ClaimSettings() {

            @Override
            public List<String> keys(String path) {
                return file.keys(path);
            }

            @Override
            public boolean getBoolean(String path, boolean fallback) {
                return file.getBoolean(path, fallback);
            }

            @Override
            public String getString(String path, String fallback) {
                return file.getString(path, fallback);
            }
        };
    }

    private static EconomyOptions economy(HoconConfig file) {
        return new EconomyOptions(
                Math.max(1, file.getLong("economy.treasury-wait-ms", 250L)),
                placeholderCurrencies(file),
                bridges(file));
    }

    private static List<EconomyOptions.PlaceholderCurrency> placeholderCurrencies(HoconConfig file) {
        List<EconomyOptions.PlaceholderCurrency> found = new ArrayList<>();
        for (String id : file.keys("economy.placeholder")) {
            String path = "economy.placeholder." + id + ".";
            found.add(new EconomyOptions.PlaceholderCurrency(
                    id,
                    file.getString(path + "balance", ""),
                    file.getString(path + "take", ""),
                    file.getString(path + "thousands", "")));
        }
        return List.copyOf(found);
    }

    private static List<EconomyOptions.Bridge> bridges(HoconConfig file) {
        List<EconomyOptions.Bridge> found = new ArrayList<>();
        for (String id : file.keys("economy.bridges")) {
            String path = "economy.bridges." + id + ".";
            found.add(new EconomyOptions.Bridge(
                    id,
                    file.getString(path + "plugin", ""),
                    file.getString(path + "class", ""),
                    file.getString(path + "access", "service"),
                    file.getString(path + "accessor", ""),
                    file.getString(path + "balance-method", ""),
                    file.getString(path + "take-method", ""),
                    file.getString(path + "argument", "offline-player"),
                    file.getString(path + "answer", "boolean"),
                    file.getString(path + "currencies", "one"),
                    file.getString(path + "currency-class", ""),
                    file.getString(path + "currency-lookup", ""),
                    file.getBoolean(path + "take-negates", false),
                    file.getString(path + "caller", "")));
        }
        return List.copyOf(found);
    }

    private static LanguageSettings language(HoconConfig file) {
        return new LanguageSettings(
                localeOf(file.getString("language.default", "en"), Locale.ENGLISH),
                file.getBoolean("language.follow-client", true),
                forcedLocale(file.getString("language.force", "")));
    }

    private static SkillsSettings.Storage storage(HoconConfig file) {
        return new SkillsSettings.Storage(
                StorageSettings.read(file, "storage", "skills.db", "uxmskills_"),
                DataSynchronizers.every(file, "storage"));
    }

    private static Map<String, Set<String>> categories(HoconConfig file) {
        Map<String, Set<String>> categories = new LinkedHashMap<>();
        for (String key : file.keys("categories")) {
            Set<String> members = new LinkedHashSet<>();
            for (String member : file.getList("categories." + key, String.class)) {
                members.add(member.trim().toUpperCase(Locale.ROOT));
            }
            categories.put(key.trim().toLowerCase(Locale.ROOT), Set.copyOf(members));
        }
        return categories;
    }

    private static Multipliers multipliers(HoconConfig file, HoconConfig boostFile) {
        Map<SkillId, Double> perSkill = new LinkedHashMap<>();
        for (String key : file.keys("experience.per-skill")) {
            perSkill.put(SkillId.of(key), file.getDouble("experience.per-skill." + key, 1.0d));
        }
        List<PermissionMultiplier> nodes = new ArrayList<>();
        for (String key : boostFile.keys("permission-multipliers")) {
            nodes.add(new PermissionMultiplier(key, boostFile.getDouble("permission-multipliers." + key, 1.0d)));
        }
        return new Multipliers(
                file.getDouble("experience.global-multiplier", 1.0d),
                perSkill,
                nodes,
                Multipliers.Mode.named(boostFile.getString("permission-mode", "highest")),
                file.getDouble("experience.maximum-multiplier", 10.0d));
    }

    private static BoostCalendar calendar(HoconConfig boostFile) {
        List<ScheduledBoost> boosts = new ArrayList<>();
        for (String key : boostFile.keys("schedule")) {
            String base = "schedule." + key + ".";
            Set<DayOfWeek> days = new LinkedHashSet<>();
            for (String day : boostFile.getList(base + "days", String.class)) {
                days.add(ScheduledBoost.dayNamed(day));
            }
            Set<SkillId> skills = new LinkedHashSet<>();
            for (String skill : boostFile.getList(base + "skills", String.class)) {
                skills.add(SkillId.of(skill));
            }
            boosts.add(new ScheduledBoost(
                    key.toLowerCase(Locale.ROOT),
                    days,
                    LocalTime.parse(boostFile.getString(base + "from", "00:00")),
                    LocalTime.parse(boostFile.getString(base + "to", "23:59")),
                    boostFile.getDouble(base + "multiplier", 1.0d),
                    skills));
        }
        return new BoostCalendar(boosts);
    }

    private static AntiFarmSettings antiFarm(HoconConfig file) {
        return new AntiFarmSettings(
                file.getBoolean("anti-farm.enabled", true),
                new AntiFarmSettings.Ledger(
                        file.getBoolean("anti-farm.ledger.enabled", true),
                        file.getDouble("anti-farm.ledger.factor", 0.0d),
                        file.getInt("anti-farm.ledger.marks-per-chunk", 4096)),
                window(file, "anti-farm.replace-window", 0.0d, 300_000L),
                window(file, "anti-farm.bone-meal", 0.2d, 600_000L),
                new AntiFarmSettings.Generated(
                        file.getBoolean("anti-farm.generated.enabled", true),
                        file.getDouble("anti-farm.generated.factor", 0.05d)),
                heat(file),
                new AntiFarmSettings.PressureRule(
                        file.getBoolean("anti-farm.pressure.enabled", true),
                        file.getDouble("anti-farm.pressure.decay-per-event", 0.9995d),
                        millis(file, "anti-farm.pressure.recovery-ms", 1_200_000L),
                        file.getDouble("anti-farm.pressure.floor", 0.05d)),
                new AntiFarmSettings.Stillness(
                        file.getBoolean("anti-farm.stillness.enabled", true),
                        millis(file, "anti-farm.stillness.after-ms", 180_000L),
                        file.getDouble("anti-farm.stillness.factor", 0.25d)),
                new AntiFarmSettings.Adjacency(
                        file.getBoolean("anti-farm.adjacency.enabled", true),
                        file.getInt("anti-farm.adjacency.minimum-neighbours", 3),
                        file.getDouble("anti-farm.adjacency.factor", 1.1d)),
                new AntiFarmSettings.FieldCycle(
                        file.getBoolean("anti-farm.field-cycle.enabled", true),
                        millis(file, "anti-farm.field-cycle.cycle-ms", 120_000L),
                        file.getDouble("anti-farm.field-cycle.grown-factor", 1.0d),
                        file.getDouble("anti-farm.field-cycle.rushed-factor", 0.35d)),
                new AntiFarmSettings.Spawner(
                        file.getBoolean("anti-farm.spawner.enabled", true),
                        file.getDouble("anti-farm.spawner.factor", 0.1d)),
                file.getDouble("anti-farm.ceiling", 2.0d));
    }

    private static AntiFarmSettings.Window window(HoconConfig file, String path, double factor, long lifetime) {
        return new AntiFarmSettings.Window(
                file.getBoolean(path + ".enabled", true),
                file.getDouble(path + ".factor", factor),
                millis(file, path + ".lifetime-ms", lifetime));
    }

    private static AntiFarmSettings.Heat heat(HoconConfig file) {
        return new AntiFarmSettings.Heat(
                file.getBoolean("anti-farm.heat-map.enabled", true),
                file.getInt("anti-farm.heat-map.cube-size", 16),
                file.getInt("anti-farm.heat-map.free-repeats", 32),
                file.getDouble("anti-farm.heat-map.decay-per-repeat", 0.97d),
                file.getDouble("anti-farm.heat-map.floor", 0.01d),
                millis(file, "anti-farm.heat-map.lifetime-ms", 600_000L),
                file.getInt("anti-farm.heat-map.cubes-per-player", 64));
    }

    private static PooledNotifications.Settings notifications(HoconConfig file) {
        return new PooledNotifications.Settings(
                millis(file, "notifications.pooling-window-ms", 2000L),
                file.getBoolean("notifications.action-bar", true),
                file.getBoolean("notifications.chat", false),
                file.getBoolean("notifications.boss-bar", false),
                millis(file, "notifications.boss-bar-linger-ms", 4000L),
                Math.max(0.0d, Math.min(1.0d, file.getDouble("notifications.slowed-below", 0.95d))));
    }

    private static SkillsSettings.Specialisation specialisation(HoconConfig file) {
        Map<String, Integer> nodes = new LinkedHashMap<>();
        for (String key : file.keys("specialisation.nodes")) {
            nodes.put(key, file.getInt("specialisation.nodes." + key, 0));
        }
        return new SkillsSettings.Specialisation(file.getInt("specialisation.default", 0), nodes);
    }

    private static SkillsSettings.Death death(HoconConfig file) {
        Set<SkillId> skills = new LinkedHashSet<>();
        for (String skill : file.getList("death.skills", String.class)) {
            skills.add(SkillId.of(skill));
        }
        return new SkillsSettings.Death(
                file.getBoolean("death.enabled", false),
                file.getBoolean("death.whole-level", false),
                file.getDouble("death.keep-ratio", 0.5d),
                skills);
    }

    private static SkillsSettings.Activator activator(HoconConfig file) {
        return new SkillsSettings.Activator(
                file.getBoolean("activator.enabled", false),
                file.getString("activator.material", "ENCHANTING_TABLE"),
                file.getString("activator.name", ""),
                file.getBoolean("activator.vertical-faces", true));
    }

    private static SkillsSettings.Backups backups(HoconConfig file) {
        return new SkillsSettings.Backups(
                file.getBoolean("backups.on-shutdown", true),
                Duration.ofMinutes(file.getLong("backups.interval-minutes", 360L)),
                file.getInt("backups.maximum-players", 0),
                file.getInt("backups.keep", 10));
    }

    private static SkillsSettings.Board board(HoconConfig file) {
        return new SkillsSettings.Board(
                file.getInt("leaderboard.size", 100),
                file.getInt("leaderboard.chat-lines", 10),
                Duration.ofSeconds(Math.max(1L, file.getLong("leaderboard.refresh-seconds", 120L))),
                file.getString("leaderboard.empty-head", "entity/player/wide/steve"),
                periods(file.getList("leaderboard.periods", String.class)),
                zone(file.getString("leaderboard.time-zone", "")),
                weekStart(file.getString("leaderboard.week-starts", "monday")),
                file.getInt("leaderboard.keep-windows", 12));
    }

    private static Set<BoardPeriod> periods(List<String> written) {
        if (written.isEmpty()) {
            return EnumSet.allOf(BoardPeriod.class);
        }
        Set<BoardPeriod> periods = EnumSet.noneOf(BoardPeriod.class);
        for (String word : written) {
            periods.add(BoardPeriod.byWord(word.toLowerCase(Locale.ROOT).strip())
                    .orElseThrow(() -> new IllegalArgumentException("leaderboard.periods names no period: " + word
                            + ". It takes alltime, monthly, weekly and daily")));
        }
        return periods;
    }

    private static ZoneId zone(String written) {
        if (written.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(written.strip());
        } catch (DateTimeException unknown) {
            throw new IllegalArgumentException(
                    "leaderboard.time-zone is not a time zone: " + written + ". Write one such as Europe/Istanbul",
                    unknown);
        }
    }

    private static DayOfWeek weekStart(String written) {
        try {
            return DayOfWeek.valueOf(written.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new IllegalArgumentException(
                    "leaderboard.week-starts is not a day: " + written + ". Write one such as monday", unknown);
        }
    }

    private static Duration millis(HoconConfig file, String path, long fallback) {
        return Duration.ofMillis(Math.max(0L, file.getLong(path, fallback)));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }

    private static SkillsSettings.Bar bar(HoconConfig file) {
        return new SkillsSettings.Bar(
                file.getInt("progress-bar.width", 20),
                file.getString("progress-bar.filled", "|"),
                file.getString("progress-bar.empty", "."));
    }

    private static com.uxplima.skills.domain.points.PointRules points(HoconConfig file) {
        return new com.uxplima.skills.domain.points.PointRules(
                file.getBoolean("points.enabled", false),
                Math.max(0.0d, file.getDouble("points.per-skill-level", 1.0d)),
                Math.max(0, file.getInt("points.starting", 0)),
                file.getBoolean("points.refundable", true));
    }
}
