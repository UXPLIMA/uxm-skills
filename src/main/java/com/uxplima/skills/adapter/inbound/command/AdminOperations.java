package com.uxplima.skills.adapter.inbound.command;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.skills.adapter.outbound.FileRules;
import com.uxplima.skills.adapter.outbound.PdcItemBonuses;
import com.uxplima.skills.adapter.outbound.SkillsSettings;
import com.uxplima.skills.adapter.outbound.store.BackupFiles;
import com.uxplima.skills.adapter.outbound.store.Maintenance;
import com.uxplima.skills.adapter.outbound.store.SqlProgressRepository;
import com.uxplima.skills.application.AdministerSkills;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.application.port.StatModifiers;
import com.uxplima.skills.domain.CurvePreset;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.StatId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.slf4j.Logger;

public final class AdminOperations implements AdminActions {

    private static final int SAMPLE_MAXIMUM = 100;

    private final AdministerSkills admin;
    private final Maintenance maintenance;
    private final SqlProgressRepository repository;
    private final RulesSource rules;
    private final FileRules content;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Server server;
    private final Supplier<SkillsSettings> settings;
    private final Path dataFolder;
    private final StatModifiers statModifiers;
    private final PdcItemBonuses itemBonuses;
    private final Logger logger;

    public AdminOperations(
            AdministerSkills admin,
            Maintenance maintenance,
            SqlProgressRepository repository,
            RulesSource rules,
            FileRules content,
            Messages messages,
            Scheduler scheduler,
            Server server,
            Supplier<SkillsSettings> settings,
            Path dataFolder,
            StatModifiers statModifiers,
            PdcItemBonuses itemBonuses,
            Logger logger) {
        this.admin = Objects.requireNonNull(admin, "admin");
        this.maintenance = Objects.requireNonNull(maintenance, "maintenance");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.content = Objects.requireNonNull(content, "content");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.statModifiers = Objects.requireNonNull(statModifiers, "statModifiers");
        this.itemBonuses = Objects.requireNonNull(itemBonuses, "itemBonuses");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public void reloadContent() {
        content.reload();
    }

    @Override
    public void give(Sender sender, String player, String skill, long amount) {
        onPlayerAndSkill(sender, player, skill, (id, found) -> {
            admin.give(id, found.id(), amount);
            say(sender, Keys.ADMIN_GIVEN, player, found, String.valueOf(amount));
        });
    }

    @Override
    public void take(Sender sender, String player, String skill, long amount) {
        onPlayerAndSkill(sender, player, skill, (id, found) -> {
            admin.take(id, found.id(), amount);
            say(sender, Keys.ADMIN_TAKEN, player, found, String.valueOf(amount));
        });
    }

    @Override
    public void set(Sender sender, String player, String skill, long amount) {
        onPlayerAndSkill(sender, player, skill, (id, found) -> {
            admin.set(id, found.id(), amount);
            say(sender, Keys.ADMIN_SET, player, found, String.valueOf(amount));
        });
    }

    @Override
    public void setLevel(Sender sender, String player, String skill, int level) {
        onPlayerAndSkill(sender, player, skill, (id, found) -> {
            admin.setLevel(id, found.id(), level);
            sayLevel(sender, player, found, level);
        });
    }

    @Override
    public void addLevels(Sender sender, String player, String skill, int levels) {
        onPlayerAndSkill(sender, player, skill, (id, found) -> {
            admin.addLevels(id, found.id(), levels)
                    .ifPresent(change -> sayLevel(sender, player, found, change.levelAfter()));
        });
    }

    @Override
    public void resetSkill(Sender sender, String player, String skill) {
        onPlayerAndSkill(
                sender,
                player,
                skill,
                (id, found) -> scheduler.async(() -> {
                    backupQuietly("reset");
                    admin.resetSkill(id, found.id());
                    say(sender, Keys.ADMIN_RESET_ONE, player, found, "");
                }));
    }

    @Override
    public void resetAll(Sender sender, String player) {
        onPlayer(
                sender,
                player,
                id -> scheduler.async(() -> {
                    backupQuietly("reset");
                    admin.resetAll(id);
                    messages.send(sender.bukkit(), Keys.ADMIN_RESET_ALL, Text.placeholder("player", player));
                }));
    }

    @Override
    public void warnAboutWipe(Sender sender, String word) {
        messages.send(sender.bukkit(), Keys.ADMIN_WIPE_WARNING, Text.placeholder("command", word));
    }

    @Override
    public void wipe(Sender sender) {
        CommandSender who = sender.bukkit();
        scheduler.async(() -> {
            try {
                BackupFiles.Result written =
                        maintenance.wipe(settings.get().backups().keep());
                messages.send(
                        who,
                        Keys.ADMIN_WIPED,
                        Text.placeholder("file", written.file().getFileName().toString()));
            } catch (Exception failed) {
                logger.warn("The wipe failed and nothing was changed.", failed);
                messages.send(who, Keys.ADMIN_BACKUP_FAILED);
            }
        });
    }

    @Override
    public void boost(Sender sender, String player, double multiplier, int minutes) {
        onPlayer(sender, player, id -> {
            admin.boost(id, multiplier, Duration.ofMinutes(Math.max(1, minutes)));
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_BOOST_PLAYER,
                    Text.placeholder("player", player),
                    Text.placeholder("multiplier", String.valueOf(multiplier)),
                    Text.placeholder("time", minutes + "m"));
        });
    }

    @Override
    public void boostServer(Sender sender, double multiplier, int minutes) {
        admin.boostServer(multiplier, Duration.ofMinutes(Math.max(1, minutes)));
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_BOOST_SERVER,
                Text.placeholder("multiplier", String.valueOf(multiplier)),
                Text.placeholder("time", minutes + "m"));
    }

    @Override
    public void clearBoosts(Sender sender) {
        int taken = admin.clearEveryBoost();
        messages.send(sender.bukkit(), Keys.ADMIN_BOOST_CLEARED, Text.placeholder("count", String.valueOf(taken)));
    }

    @Override
    public void backup(Sender sender) {
        CommandSender who = sender.bukkit();
        scheduler.async(() -> {
            try {
                BackupFiles.Result written =
                        maintenance.backup("manual", settings.get().backups().keep());
                messages.send(
                        who,
                        Keys.ADMIN_BACKUP_MADE,
                        Text.placeholder("rows", String.valueOf(written.rows())),
                        Text.placeholder("file", written.file().getFileName().toString()));
            } catch (Exception failed) {
                logger.warn("The backup could not be written.", failed);
                messages.send(who, Keys.ADMIN_BACKUP_FAILED);
            }
        });
    }

    @Override
    public void restore(Sender sender, String file) {
        CommandSender who = sender.bukkit();
        scheduler.async(() -> {
            try {
                BackupFiles.Result read =
                        maintenance.restore(dataFolder.resolve("backups").resolve(file));
                messages.send(
                        who,
                        Keys.ADMIN_BACKUP_LOADED,
                        Text.placeholder("rows", String.valueOf(read.rows())),
                        Text.placeholder("file", file));
            } catch (Exception failed) {
                logger.warn("The backup {} could not be read. Nothing was changed.", file, failed);
                messages.send(who, Keys.ADMIN_BACKUP_FAILED);
            }
        });
    }

    @Override
    public void inspect(Sender sender, String player) {
        onPlayer(
                sender,
                player,
                id -> scheduler.async(() -> {
                    Map<SkillId, AdministerSkills.Line> lines = admin.inspect(id);
                    messages.send(
                            sender.bukkit(),
                            Keys.ADMIN_INSPECT_HEADER,
                            Text.placeholder("player", player),
                            Text.placeholder("total", String.valueOf(admin.totalLevel(id))));
                    for (AdministerSkills.Line line : lines.values()) {
                        messages.send(
                                sender.bukkit(),
                                Keys.ADMIN_INSPECT_LINE,
                                Text.placeholder("skill", line.skill().id().value()),
                                Text.placeholder("skill_level", String.valueOf(line.level())),
                                Text.placeholder("experience", String.valueOf(line.experience())));
                    }
                }));
    }

    @Override
    public void diagnose(Sender sender) {
        CommandSender who = sender.bukkit();
        scheduler.async(() -> {
            try {
                Path written = maintenance.diagnose(dataFolder.resolve("reports"));
                messages.send(
                        who,
                        Keys.ADMIN_DIAGNOSED,
                        Text.placeholder("file", written.getFileName().toString()));
            } catch (Exception failed) {
                logger.warn("The diagnostic report could not be written.", failed);
                messages.send(who, Keys.ADMIN_BACKUP_FAILED);
            }
        });
    }

    @Override
    public void importFrom(Sender sender, String folder) {
        CommandSender who = sender.bukkit();
        scheduler.async(() -> {
            try {
                Maintenance.Imported imported =
                        maintenance.importFrom(folder, settings.get().backups().keep());
                for (String problem : imported.problems()) {
                    logger.warn("Import: {}", problem);
                }
                messages.send(
                        who,
                        Keys.ADMIN_IMPORTED,
                        Text.placeholder("players", String.valueOf(imported.players())),
                        Text.placeholder("rows", String.valueOf(imported.rows())));
            } catch (Exception failed) {
                logger.warn("The import failed and nothing was changed.", failed);
                messages.send(who, Keys.ADMIN_IMPORT_FAILED);
            }
        });
    }

    @Override
    public void addModifier(Sender sender, String player, String stat, String id, double amount, int minutes) {
        onPlayerAndStat(sender, player, stat, (owner, found) -> {
            statModifiers.add(owner, found, id, amount, Duration.ofMinutes(Math.max(0, minutes)));
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_MODIFIER_ADDED,
                    Text.placeholder("player", player),
                    Text.placeholder("stat", found.value()),
                    Text.placeholder("amount", String.valueOf(amount)),
                    Text.placeholder("id", id));
        });
    }

    @Override
    public void markHeldItem(Sender sender, double multiplier) {
        if (!(sender.bukkit() instanceof Player operator)) {
            messages.send(sender.bukkit(), Keys.COMMAND_PLAYER_ONLY);
            return;
        }
        ItemStack held = operator.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            messages.send(operator, Keys.ADMIN_NOTHING_HELD);
            return;
        }
        if (!Double.isFinite(multiplier) || multiplier < 0.0d) {
            messages.send(operator, Keys.ADMIN_BAD_MULTIPLIER, Text.placeholder("input", String.valueOf(multiplier)));
            return;
        }
        operator.getInventory().setItemInMainHand(itemBonuses.mark(held, multiplier));
        messages.send(operator, Keys.ADMIN_ITEM_MARKED, Text.placeholder("multiplier", Numbers.rate(multiplier)));
    }

    @Override
    public void printCurves(Sender sender) {
        messages.send(sender.bukkit(), Keys.ADMIN_CURVES_HEADER);
        for (CurvePreset preset : CurvePreset.values()) {
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_CURVES_PRESET,
                    Text.placeholder(
                            "preset",
                            preset.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-')),
                    Text.placeholder("formula", preset.formula()),
                    Text.placeholder("base", Numbers.rate(preset.defaultBase())));
            for (CurvePreset.Sample sample : preset.samples(SAMPLE_MAXIMUM, 1, 10, 50, SAMPLE_MAXIMUM)) {
                messages.send(
                        sender.bukkit(),
                        Keys.ADMIN_CURVES_SAMPLE,
                        Text.placeholder("at", String.valueOf(sample.level())),
                        Text.placeholder("cost", String.valueOf(sample.cost())),
                        Text.placeholder("total", String.valueOf(sample.total())));
            }
        }
    }

    @Override
    public void markHeldItemSkill(Sender sender, String skill, double multiplier) {
        withHeldItem(sender, (operator, held) -> {
            java.util.Optional<Skill> found = skillOf(skill);
            if (found.isEmpty()) {
                messages.send(operator, Keys.UNKNOWN_SKILL, Text.placeholder("input", skill));
                return;
            }
            if (!Double.isFinite(multiplier) || multiplier < 0.0d) {
                messages.send(
                        operator, Keys.ADMIN_BAD_MULTIPLIER, Text.placeholder("input", String.valueOf(multiplier)));
                return;
            }
            operator.getInventory()
                    .setItemInMainHand(itemBonuses.markSkill(held, found.get().id(), multiplier));
            messages.send(
                    operator,
                    Keys.ADMIN_ITEM_SKILL_MARKED,
                    Text.placeholder("skill", skill),
                    Text.placeholder("multiplier", Numbers.rate(multiplier)));
        });
    }

    @Override
    public void markHeldItemStat(Sender sender, String stat, double amount) {
        withHeldItem(sender, (operator, held) -> {
            java.util.Optional<StatId> found = statOf(stat);
            if (found.isEmpty()) {
                messages.send(operator, Keys.UNKNOWN_STAT, Text.placeholder("input", stat));
                return;
            }
            if (!Double.isFinite(amount)) {
                messages.send(operator, Keys.ADMIN_BAD_MULTIPLIER, Text.placeholder("input", String.valueOf(amount)));
                return;
            }
            operator.getInventory().setItemInMainHand(itemBonuses.markStat(held, found.get(), amount));
            messages.send(
                    operator,
                    Keys.ADMIN_ITEM_STAT_MARKED,
                    Text.placeholder("stat", stat),
                    Text.placeholder("amount", Numbers.rate(amount)));
        });
    }

    private void withHeldItem(Sender sender, java.util.function.BiConsumer<Player, ItemStack> what) {
        if (!(sender.bukkit() instanceof Player operator)) {
            messages.send(sender.bukkit(), Keys.COMMAND_PLAYER_ONLY);
            return;
        }
        ItemStack held = operator.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            messages.send(operator, Keys.ADMIN_NOTHING_HELD);
            return;
        }
        what.accept(operator, held);
    }

    @Override
    public void removeModifier(Sender sender, String player, String stat, String id) {
        onPlayerAndStat(sender, player, stat, (owner, found) -> {
            statModifiers.remove(owner, found, id);
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_MODIFIER_REMOVED,
                    Text.placeholder("player", player),
                    Text.placeholder("stat", found.value()),
                    Text.placeholder("id", id));
        });
    }

    @FunctionalInterface
    private interface OnStat {
        void run(UUID player, StatId stat);
    }

    private void onPlayerAndStat(Sender sender, String player, String stat, OnStat then) {
        onPlayer(sender, player, id -> {
            java.util.Optional<StatId> found = statOf(stat);
            if (found.isEmpty()) {
                messages.send(sender.bukkit(), Keys.UNKNOWN_STAT, Text.placeholder("input", stat));
                return;
            }
            then.run(id, found.get());
        });
    }

    private java.util.Optional<StatId> statOf(String written) {
        try {
            StatId id = StatId.of(written);
            return rules.catalogue().stat(id).map(found -> id);
        } catch (IllegalArgumentException notAName) {
            return java.util.Optional.empty();
        }
    }

    @Override
    public void recalculate(Sender sender) {
        CommandSender who = sender.bukkit();
        scheduler.async(() -> {
            int rows = repository.recalculateLevels();
            messages.send(who, Keys.ADMIN_RECALCULATED, Text.placeholder("rows", String.valueOf(rows)));
        });
    }

    @FunctionalInterface
    private interface OnBoth {
        void run(UUID player, Skill skill);
    }

    private void onPlayerAndSkill(Sender sender, String player, String skill, OnBoth then) {
        onPlayer(sender, player, id -> {
            Optional<Skill> found = skillOf(skill);
            if (found.isEmpty()) {
                messages.send(sender.bukkit(), Keys.UNKNOWN_SKILL, Text.placeholder("input", skill));
                return;
            }
            then.run(id, found.get());
        });
    }

    private void onPlayer(Sender sender, String player, java.util.function.Consumer<UUID> then) {
        Optional<UUID> id = Targets.idOf(server, player);
        if (id.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_PLAYER, Text.placeholder("input", player));
            return;
        }
        then.accept(id.get());
    }

    private Optional<Skill> skillOf(String written) {
        try {
            return rules.catalogue().skill(SkillId.of(written)).filter(Skill::enabled);
        } catch (IllegalArgumentException notAName) {
            return Optional.empty();
        }
    }

    private void say(Sender sender, Keys key, String player, Skill skill, String amount) {
        messages.send(
                sender.bukkit(),
                key,
                Text.placeholder("player", player),
                Text.placeholder("skill", skill.id().value()),
                Text.placeholder("amount", amount));
    }

    private void sayLevel(Sender sender, String player, Skill skill, int level) {
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_LEVEL_SET,
                Text.placeholder("player", player),
                Text.placeholder("skill", skill.id().value()),
                Text.placeholder("skill_level", String.valueOf(level)));
    }

    private void backupQuietly(String reason) {
        try {
            maintenance.backup(reason, settings.get().backups().keep());
        } catch (Exception failed) {
            logger.warn("The backup before a {} could not be written.", reason, failed);
        }
    }
}
