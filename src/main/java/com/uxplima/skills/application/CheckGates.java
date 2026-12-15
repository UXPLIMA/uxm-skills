package com.uxplima.skills.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.Conditions;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;

public final class CheckGates {

    public record Refusal(Skill skill, int needed, int held) {

        public Refusal {
            Objects.requireNonNull(skill, "skill");
        }
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final Conditions conditions;

    public CheckGates(RulesSource rules, ProgressRepository repository, Conditions conditions) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.conditions = Objects.requireNonNull(conditions, "conditions");
    }

    public boolean anyGates() {
        for (Skill skill : rules.catalogue().enabledSkills()) {
            if (!skill.gates().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public Optional<Refusal> refusesItem(UUID player, String material) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(material, "material");
        for (Skill skill : rules.catalogue().enabledSkills()) {
            Optional<Integer> needed = skill.gates().levelFor(material);
            if (needed.isEmpty()) {
                continue;
            }
            int held = skill.levelFor(heldBy(player, skill.id()).experience());
            if (held < needed.get()) {
                return Optional.of(new Refusal(skill, needed.get(), held));
            }
        }
        return Optional.empty();
    }

    public Optional<Refusal> refusesBlock(UUID player, String material) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(material, "material");
        for (Skill skill : rules.catalogue().enabledSkills()) {
            List<String> needed = skill.gates().conditionsFor(material);
            if (needed.isEmpty()) {
                continue;
            }
            if (!conditions.pass(player, needed)) {
                int held = skill.levelFor(heldBy(player, skill.id()).experience());
                return Optional.of(new Refusal(skill, 0, held));
            }
        }
        return Optional.empty();
    }

    private SkillProgress heldBy(UUID player, SkillId skill) {
        return repository.peek(player, skill).orElseGet(() -> SkillProgress.empty(player, skill));
    }
}
