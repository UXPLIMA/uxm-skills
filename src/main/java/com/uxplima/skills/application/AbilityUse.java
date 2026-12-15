package com.uxplima.skills.application;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.skills.application.port.AbilityCosts;
import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.Players;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.AbilityKind;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.antifarm.RateBreakdown;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceCatalogue;

public final class AbilityUse {

    public record Active(Ability ability, SkillId skill, int level, double value) {

        public Active {
            Objects.requireNonNull(ability, "ability");
            Objects.requireNonNull(skill, "skill");
        }
    }

    private final RulesSource rules;
    private final ViewProgress views;
    private final GrantExperience grant;
    private final Players players;
    private final AbilityCosts costs;
    private final Clock clock;

    private final Map<UUID, Map<AbilityId, Long>> lastUsed = new ConcurrentHashMap<>();
    private final Map<UUID, Map<AbilityId, Long>> lastPaid = new ConcurrentHashMap<>();

    public AbilityUse(
            RulesSource rules,
            ViewProgress views,
            GrantExperience grant,
            Players players,
            AbilityCosts costs,
            Clock clock) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.views = Objects.requireNonNull(views, "views");
        this.grant = Objects.requireNonNull(grant, "grant");
        this.players = Objects.requireNonNull(players, "players");
        this.costs = Objects.requireNonNull(costs, "costs");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public List<Active> activeFor(UUID player, Occurrence occurrence, AbilityKind kind) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(kind, "kind");
        List<Active> found = new ArrayList<>(1);
        for (SourceCatalogue.Payer payer : rules.sources().payersFor(occurrence)) {
            found.addAll(activeFor(player, payer.skill(), kind));
        }
        return List.copyOf(found);
    }

    public List<Active> activeFor(UUID player, SkillId skill, AbilityKind kind) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(kind, "kind");
        if (rules.catalogue().skill(skill).filter(Skill::enabled).isEmpty()) {
            return List.of();
        }
        List<Active> found = new ArrayList<>(1);
        for (ViewProgress.AbilityView view : views.abilities(player, skill)) {
            if (view.ability().kind() != kind || !view.unlocked() || view.suppressed()) {
                continue;
            }
            found.add(new Active(view.ability(), skill, view.level(), view.value()));
        }
        return List.copyOf(found);
    }

    public List<Active> activeAnywhere(UUID player, AbilityKind kind) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kind, "kind");
        List<Active> found = new ArrayList<>(1);
        for (Skill skill : rules.catalogue().enabledSkills()) {
            found.addAll(activeFor(player, skill.id(), kind));
        }
        return List.copyOf(found);
    }

    public boolean take(UUID player, Active active) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(active, "active");
        Duration cooldown = active.ability().cooldown();
        if (!cooldown.isZero()) {
            long now = clock.millis();
            Map<AbilityId, Long> mine = lastUsed.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>());
            Long last = mine.get(active.ability().id());
            if (last != null && now - last < cooldown.toMillis()) {
                return false;
            }
            mine.put(active.ability().id(), now);
        }
        if (!costs.charge(player, active.ability().cost())) {
            return false;
        }
        payForUse(player, active);
        return true;
    }

    public boolean rolls(Active active, double roll) {
        double chance = active.ability().chance();
        return chance <= 0.0d ? true : roll < chance;
    }

    private void payForUse(UUID player, Active active) {
        long amount = active.ability().experienceOnUse();
        if (amount <= 0L) {
            return;
        }
        long now = clock.millis();
        Duration gap = active.ability().experienceCooldown();
        Map<AbilityId, Long> mine = lastPaid.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>());
        Long last = mine.get(active.ability().id());
        if (last != null && now - last < gap.toMillis()) {
            return;
        }
        mine.put(active.ability().id(), now);
        grant.grant(player, active.skill(), amount, RateBreakdown.unchanged());
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        lastUsed.remove(player);
        lastPaid.remove(player);
    }

    public boolean isOnline(UUID player) {
        return players.isOnline(player);
    }
}
