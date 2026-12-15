package com.uxplima.skills.application;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.Actions;
import com.uxplima.skills.application.port.Ledgers;
import com.uxplima.skills.application.port.Notifications;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.LevelChange;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;
import com.uxplima.skills.domain.antifarm.RateBreakdown;

public final class GrantExperience {

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final Ledgers ledgers;
    private final Actions actions;
    private final Notifications notifications;
    private final ExperienceBoards boards;

    public GrantExperience(
            RulesSource rules,
            ProgressRepository repository,
            Ledgers ledgers,
            Actions actions,
            Notifications notifications,
            ExperienceBoards boards) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ledgers = Objects.requireNonNull(ledgers, "ledgers");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.notifications = Objects.requireNonNull(notifications, "notifications");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public Optional<LevelChange> grant(UUID player, SkillId skill, long amount, RateBreakdown rate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(rate, "rate");
        if (amount <= 0L) {
            return Optional.empty();
        }
        Optional<Skill> found = liveSkill(skill);
        if (found.isEmpty() || !repository.isActiveFor(player)) {
            return Optional.empty();
        }
        Skill live = found.get();
        ProgressRepository.Applied applied =
                repository.apply(player, skill, progress -> progress.plus(amount, live.curve()));
        LevelChange change = new LevelChange(applied.before(), applied.after(), live.curve());
        boards.earned(player, skill, change.delta(), change.levelAfter() - change.levelBefore());
        notifications.pool(player, live, change.delta(), change.after().experience(), rate);
        announce(player, live, change);
        return Optional.of(change);
    }

    public Optional<LevelChange> set(UUID player, SkillId skill, long experience) {
        return change(
                player,
                skill,
                (progress, live) -> new SkillProgress(
                        player, skill, Math.min(experience, live.curve().maximumTotal())));
    }

    public Optional<LevelChange> take(UUID player, SkillId skill, long amount) {
        return change(player, skill, (progress, live) -> progress.minus(amount));
    }

    public Optional<LevelChange> setLevel(UUID player, SkillId skill, int level) {
        return change(
                player,
                skill,
                (progress, live) -> progress.atLevel(
                        Math.max(1, Math.min(level, live.curve().maximumLevel())), live.curve()));
    }

    public Optional<LevelChange> addLevels(UUID player, SkillId skill, int levels) {
        return change(player, skill, (progress, live) -> {
            int wanted = progress.levelOn(live.curve()) + levels;
            return progress.atLevel(Math.max(1, Math.min(wanted, live.curve().maximumLevel())), live.curve());
        });
    }

    public Optional<LevelChange> onDeath(UUID player, SkillId skill, double keepRatio, boolean wholeLevel) {
        return change(player, skill, (progress, live) -> {
            if (!wholeLevel) {
                return progress.keepingRatioOfLevel(keepRatio, live.curve());
            }
            int below = Math.max(1, progress.levelOn(live.curve()) - 1);
            return progress.atLevel(below, live.curve());
        });
    }

    public SkillProgress progressOf(UUID player, SkillId skill) {
        return repository.find(player, skill);
    }

    private interface Change {
        SkillProgress apply(SkillProgress progress, Skill skill);
    }

    private Optional<LevelChange> change(UUID player, SkillId skill, Change change) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Optional<Skill> found = liveSkill(skill);
        if (found.isEmpty() || !repository.isActiveFor(player)) {
            return Optional.empty();
        }
        Skill live = found.get();
        ProgressRepository.Applied applied = repository.apply(player, skill, progress -> change.apply(progress, live));
        LevelChange moved = new LevelChange(applied.before(), applied.after(), live.curve());
        announce(player, live, moved);
        return Optional.of(moved);
    }

    private void announce(UUID player, Skill skill, LevelChange change) {
        if (change.isLevelUp()) {
            actions.run(player, rules.levelUpActions(), values(skill, change));
        }
        if (!change.reachedMaximum() || skill.capstone().isEmpty()) {
            return;
        }
        if (!ledgers.claimCapstone(player, skill.id())) {
            return;
        }
        actions.run(player, rules.capstoneActions(), values(skill, change));
        actions.run(player, skill.capstone().actions(), values(skill, change));
    }

    private static Map<String, Object> values(Skill skill, LevelChange change) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("skill", skill.display().name());
        values.put("skill_id", skill.id().value());
        values.put("level", String.valueOf(change.levelAfter()));
        values.put("skill_level", String.valueOf(change.levelAfter()));
        values.put("previous_level", String.valueOf(change.levelBefore()));
        values.put("experience", String.valueOf(change.after().experience()));
        values.put("gained", String.valueOf(change.delta()));
        values.put("badge", skill.capstone().badge());
        values.put("maximum", String.valueOf(skill.curve().maximumLevel()));
        values.put(
                "percent",
                Numbers.rate(100.0d * skill.curve().fractionInto(change.after().experience())));
        return values;
    }

    private Optional<Skill> liveSkill(SkillId skill) {
        return rules.catalogue().skill(skill).filter(Skill::enabled);
    }
}
