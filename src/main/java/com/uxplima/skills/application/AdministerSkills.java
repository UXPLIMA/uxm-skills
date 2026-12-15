package com.uxplima.skills.application;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.BoostStore;
import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.Ledgers;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.ResourceStore;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.LevelChange;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;
import com.uxplima.skills.domain.antifarm.RateBreakdown;

public final class AdministerSkills {

    public record Line(Skill skill, long experience, int level) {

        public Line {
            Objects.requireNonNull(skill, "skill");
        }
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final GrantExperience grant;
    private final Ledgers ledgers;
    private final BoostStore boosts;

    private final ResourceStore pools;
    private final Clock clock;
    private final ExperienceBoards boards;

    public AdministerSkills(
            RulesSource rules,
            ProgressRepository repository,
            GrantExperience grant,
            Ledgers ledgers,
            BoostStore boosts,
            ResourceStore pools,
            Clock clock,
            ExperienceBoards boards) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.grant = Objects.requireNonNull(grant, "grant");
        this.ledgers = Objects.requireNonNull(ledgers, "ledgers");
        this.boosts = Objects.requireNonNull(boosts, "boosts");
        this.pools = Objects.requireNonNull(pools, "pools");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public Optional<LevelChange> give(UUID player, SkillId skill, long amount) {
        return grant.grant(player, skill, amount, RateBreakdown.unchanged());
    }

    public Optional<LevelChange> take(UUID player, SkillId skill, long amount) {
        return grant.take(player, skill, amount);
    }

    public Optional<LevelChange> set(UUID player, SkillId skill, long amount) {
        return grant.set(player, skill, amount);
    }

    public Optional<LevelChange> setLevel(UUID player, SkillId skill, int level) {
        return grant.setLevel(player, skill, level);
    }

    public Optional<LevelChange> addLevels(UUID player, SkillId skill, int levels) {
        return grant.addLevels(player, skill, levels);
    }

    public Optional<LevelChange> resetSkill(UUID player, SkillId skill) {
        return grant.set(player, skill, 0L);
    }

    public void resetAll(UUID player) {
        Objects.requireNonNull(player, "player");
        repository.clear(player);
        ledgers.clear(player);
        pools.clear(player);
        boards.erase(player);
    }

    public void boost(UUID player, double multiplier, Duration duration) {
        Objects.requireNonNull(player, "player");
        boosts.put(player, boostOf(multiplier, duration));
    }

    public void boostServer(double multiplier, Duration duration) {
        boosts.putServer(boostOf(multiplier, duration));
    }

    public void clearBoost(UUID player) {
        Objects.requireNonNull(player, "player");
        boosts.clear(player);
    }

    public void clearServerBoost() {
        boosts.clearServer();
    }

    public int clearEveryBoost() {
        return boosts.clearEvery();
    }

    private BoostStore.Boost boostOf(double multiplier, Duration duration) {
        Objects.requireNonNull(duration, "duration");
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException("a boost lasts a positive length of time");
        }
        return new BoostStore.Boost(
                multiplier, Instant.ofEpochMilli(clock.millis()).plus(duration));
    }

    public Map<SkillId, Line> inspect(UUID player) {
        Objects.requireNonNull(player, "player");
        Map<SkillId, Line> lines = new LinkedHashMap<>();
        for (Skill skill : rules.catalogue().enabledSkills()) {
            SkillProgress progress = repository.find(player, skill.id());
            lines.put(skill.id(), new Line(skill, progress.experience(), skill.levelFor(progress.experience())));
        }
        return Map.copyOf(lines);
    }

    public int totalLevel(UUID player) {
        Objects.requireNonNull(player, "player");
        Map<SkillId, Long> experience = new LinkedHashMap<>();
        for (Map.Entry<SkillId, SkillProgress> row : repository.findAll(player).entrySet()) {
            experience.put(row.getKey(), row.getValue().experience());
        }
        return rules.catalogue().totalLevel(experience);
    }

    public boolean isActiveFor(UUID player) {
        return repository.isActiveFor(player);
    }
}
