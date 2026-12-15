package com.uxplima.skills.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.skills.application.ManageResources;
import com.uxplima.skills.application.ViewAntiFarm;
import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.StatId;
import com.uxplima.skills.domain.Trait;
import com.uxplima.skills.domain.resource.Resource;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import org.jspecify.annotations.Nullable;

public final class SkillsPlaceholders implements PlaceholderProvider {

    public static final String ABSENT = "-";

    private record Snapshot(Map<String, String> values) {}

    private final RulesSource rules;
    private final ViewProgress views;
    private final ViewAntiFarm rates;
    private final Leaderboard leaderboard;
    private final ManageResources resources;
    private final BoardPlaceholders boards;
    private final Server server;

    private final SkillsSettings.Bar bar;

    private final Scheduler scheduler;

    private final TaskHandle task;

    private final Map<UUID, Snapshot> snapshots = new ConcurrentHashMap<>();

    public SkillsPlaceholders(
            RulesSource rules,
            ViewProgress views,
            ViewAntiFarm rates,
            Leaderboard leaderboard,
            ManageResources resources,
            BoardPlaceholders boards,
            Scheduler scheduler,
            Server server,
            SkillsSettings.Bar bar,
            Duration refresh) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.resources = Objects.requireNonNull(resources, "resources");
        this.boards = Objects.requireNonNull(boards, "boards");
        this.views = Objects.requireNonNull(views, "views");
        this.rates = Objects.requireNonNull(rates, "rates");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        this.server = Objects.requireNonNull(server, "server");
        this.bar = Objects.requireNonNull(bar, "bar");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(refresh, "refresh");
        this.scheduler = scheduler;
        this.task = scheduler.globalTimer(refresh, refresh, handle -> republish());
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String path) {
        Objects.requireNonNull(path, "path");
        String key = path.toLowerCase(Locale.ROOT);
        @Nullable String board = boards.answer(player, key);
        if (board != null || boards.isBoardKey(key)) {
            return board;
        }
        if (player == null) {
            return ABSENT;
        }
        Snapshot snapshot = snapshots.get(player.getUniqueId());
        if (snapshot == null) {
            return isOurs(key) ? ABSENT : null;
        }
        String value = snapshot.values().get(key);
        if (value != null) {
            return value;
        }
        return isOurs(key) ? ABSENT : null;
    }

    public void close() {
        task.cancel();
        snapshots.clear();
    }

    private void republish() {
        List<UUID> online = new ArrayList<>();
        for (Player player : server.getOnlinePlayers()) {
            online.add(player.getUniqueId());
        }
        scheduler.async(() -> {
            for (UUID player : online) {
                snapshots.put(player, snapshotOf(player));
            }
            snapshots.keySet().retainAll(online);
        });
    }

    private Snapshot snapshotOf(UUID player) {
        Map<String, String> values = new LinkedHashMap<>();
        for (ViewProgress.SkillView view : views.all(player)) {
            putSkill(values, view);
            OptionalInt position = leaderboard.positionOf(player, Leaderboard.Board.SKILL, Optional.of(view.id()));
            values.put(
                    view.id().value() + "_position",
                    position.isPresent() ? String.valueOf(position.getAsInt()) : ABSENT);
        }
        values.put("total_level", String.valueOf(views.totalLevel(player)));
        ViewAntiFarm.Rate rate = rates.of(player);
        values.put("rate", Numbers.rate(rate.total() * 100.0d));
        values.put("rate_reason", rate.worst().map(term -> term.key()).orElse(ABSENT));
        putAbilities(values, player);
        putStats(values, player);
        putResources(values, player);
        return new Snapshot(Map.copyOf(values));
    }

    private void putSkill(Map<String, String> values, ViewProgress.SkillView view) {
        String skill = view.id().value();
        values.put(skill + "_level", String.valueOf(view.level()));
        values.put(skill + "_experience", String.valueOf(view.experience()));
        values.put(skill + "_into", String.valueOf(view.into()));
        values.put(skill + "_next", String.valueOf(view.toNext()));
        values.put(skill + "_cost", String.valueOf(view.cost()));
        values.put(skill + "_percent", Numbers.rate(view.percent()));
        values.put(skill + "_multiplier", Numbers.rate(view.multiplier()));
        values.put(skill + "_maximum", String.valueOf(view.skill().curve().maximumLevel()));
        values.put(skill + "_bar", bar(view.percent()));
        values.put(
                skill + "_badge",
                view.finished() ? view.skill().capstone().badge().fallback() : ABSENT);
    }

    private void putAbilities(Map<String, String> values, UUID player) {
        for (Ability ability : rules.catalogue().allAbilities()) {
            AbilityId id = ability.id();
            values.put("ability_" + id.value(), Numbers.rate(views.abilityValue(player, id)));
        }
    }

    private void putResources(Map<String, String> values, UUID player) {
        for (Resource resource : rules.resources().enabled()) {
            String id = resource.id().value();
            values.put("resource_" + id, Numbers.rate(resources.amount(player, resource.id())));
            values.put("resource_" + id + "_maximum", Numbers.rate(resources.maximum(player, resource.id())));
            values.put("resource_" + id + "_percent", Numbers.rate(resources.fraction(player, resource.id()) * 100.0d));
            values.put("resource_" + id + "_bar", bar(resources.fraction(player, resource.id()) * 100.0d));
        }
    }

    private void putStats(Map<String, String> values, UUID player) {
        for (ViewProgress.StatView view : views.stats(player)) {
            StatId id = view.stat().id();
            values.put("stat_" + id.value(), Numbers.rate(view.value()));
            values.put("stat_" + id.value() + "_points", String.valueOf(view.points()));
        }
        for (Trait trait : Trait.values()) {
            values.put("trait_" + trait.key(), Numbers.rate(views.traitValue(player, trait)));
        }
    }

    private boolean isOurs(String key) {
        if (key.startsWith("stat_") || key.startsWith("ability_") || key.startsWith("trait_")) {
            return true;
        }
        if (key.equals("total_level") || key.equals("rate") || key.equals("rate_reason")) {
            return true;
        }
        if (key.startsWith("resource_") && namesAResource(key)) {
            return true;
        }
        int underscore = key.indexOf('_');
        if (underscore < 0) {
            return false;
        }
        try {
            return rules.catalogue()
                    .skill(SkillId.of(key.substring(0, underscore)))
                    .isPresent();
        } catch (IllegalArgumentException notAName) {
            return false;
        }
    }

    private boolean namesAResource(String key) {
        String rest = key.substring("resource_".length());
        for (Resource resource : rules.resources().enabled()) {
            String id = resource.id().value();
            if (rest.equals(id)
                    || rest.equals(id + "_maximum")
                    || rest.equals(id + "_percent")
                    || rest.equals(id + "_bar")) {
                return true;
            }
        }
        return false;
    }

    private String bar(double percent) {
        return bar.draw(percent);
    }
}
