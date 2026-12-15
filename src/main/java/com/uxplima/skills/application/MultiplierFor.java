package com.uxplima.skills.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.BoostStore;
import com.uxplima.skills.application.port.Claims;
import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.ItemBonuses;
import com.uxplima.skills.application.port.Players;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.boost.Multipliers;

public final class MultiplierFor implements com.uxplima.skills.application.port.MultiplierSource {

    private final RulesSource rules;
    private final Players players;
    private final ItemBonuses items;
    private final BoostStore boosts;
    private final Claims claims;
    private final Clock clock;

    public MultiplierFor(
            RulesSource rules, Players players, ItemBonuses items, BoostStore boosts, Claims claims, Clock clock) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.players = Objects.requireNonNull(players, "players");
        this.items = Objects.requireNonNull(items, "items");
        this.boosts = Objects.requireNonNull(boosts, "boosts");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Multipliers.Total forPlayer(UUID player, SkillId skill, Optional<BlockRef> where) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(where, "where");
        Multipliers table = rules.multipliers();
        return table.totalFor(
                skill,
                node -> players.hasPermission(player, node),
                items.held(player, skill),
                items.worn(player, skill),
                boostFor(player, skill),
                regionFor(player, where));
    }

    @Override
    public double forSkill(UUID player, SkillId skill) {
        return forPlayer(player, skill, players.locationOf(player)).value();
    }

    public double boostFor(UUID player, SkillId skill) {
        Instant now = Instant.ofEpochMilli(clock.millis());
        double total = rules.calendar().multiplierFor(skill, clock.now());
        total *= liveFactor(boosts.find(player), now);
        total *= liveFactor(boosts.server(), now);
        return total;
    }

    private static double liveFactor(Optional<BoostStore.Boost> boost, Instant now) {
        return boost.filter(live -> live.isLiveAt(now))
                .map(BoostStore.Boost::multiplier)
                .orElse(1.0d);
    }

    private double regionFor(UUID player, Optional<BlockRef> where) {
        return where.map(block -> claims.multiplierFor(player, block)).orElse(1.0d);
    }
}
