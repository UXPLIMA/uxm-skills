package com.uxplima.skills.application;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.AbilityPurchases;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.points.PointBudget;
import com.uxplima.skills.domain.points.PointRules;

public final class SpendAbilityPoints {

    public enum Refusal {
        DISABLED,

        UNKNOWN,

        LOCKED,

        AT_MAXIMUM,

        TOO_EXPENSIVE
    }

    public sealed interface Result {

        record Bought(Ability ability, int level, int cost, PointBudget after) implements Result {}

        record Refused(Refusal reason, PointBudget budget, int cost) implements Result {}
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final AbilityPurchases purchases;

    public SpendAbilityPoints(RulesSource rules, ProgressRepository repository, AbilityPurchases purchases) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.purchases = Objects.requireNonNull(purchases, "purchases");
    }

    public boolean enabled() {
        return rules.points().enabled();
    }

    public PointBudget budget(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        PointRules point = rules.points();
        SkillCatalogue catalogue = rules.catalogue();
        Optional<Skill> found = catalogue.skill(skill);
        if (!point.enabled() || found.isEmpty()) {
            return new PointBudget(0, 0);
        }
        int level = found.get().levelFor(repository.find(player, skill).experience());
        return new PointBudget(point.earnedAt(level), spentIn(player, skill, catalogue));
    }

    public Map<AbilityId, Integer> bought(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        return rules.points().enabled() ? purchases.of(player, skill) : Map.of();
    }

    public int levelOf(UUID player, Ability ability, int skillLevel) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ability, "ability");
        if (!rules.points().enabled()) {
            return ability.levelAt(skillLevel);
        }
        if (skillLevel < ability.unlockLevel()) {
            return Ability.LOCKED;
        }
        return Math.min(purchases.levelOf(player, ability.id()), ability.maximumLevel());
    }

    public Result buy(UUID player, AbilityId id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        PointRules point = rules.points();
        SkillCatalogue catalogue = rules.catalogue();
        Optional<Ability> ability = catalogue.ability(id).filter(Ability::enabled);
        Optional<SkillId> owner = catalogue.ownerOf(id);
        if (!point.enabled()) {
            return new Result.Refused(Refusal.DISABLED, new PointBudget(0, 0), 0);
        }
        if (ability.isEmpty() || owner.isEmpty()) {
            return new Result.Refused(Refusal.UNKNOWN, new PointBudget(0, 0), 0);
        }
        return buyOne(player, ability.get(), owner.get());
    }

    private Result buyOne(UUID player, Ability ability, SkillId skill) {
        PointBudget budget = budget(player, skill);
        int level = purchases.levelOf(player, ability.id());
        int next = level + 1;
        int cost = ability.pointCostOf(next);
        Optional<Skill> found = rules.catalogue().skill(skill);
        int skillLevel = found.map(
                        one -> one.levelFor(repository.find(player, skill).experience()))
                .orElse(0);
        if (skillLevel < ability.unlockLevel()) {
            return new Result.Refused(Refusal.LOCKED, budget, cost);
        }
        if (next > ability.maximumLevel()) {
            return new Result.Refused(Refusal.AT_MAXIMUM, budget, cost);
        }
        if (!budget.canAfford(cost)) {
            return new Result.Refused(Refusal.TOO_EXPENSIVE, budget, cost);
        }
        purchases.set(player, skill, ability.id(), next);
        return new Result.Bought(ability, next, cost, budget.spend(cost));
    }

    public int refund(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        if (!rules.points().enabled() || !rules.points().refundable()) {
            return 0;
        }
        int spent = spentIn(player, skill, rules.catalogue());
        purchases.refund(player, skill);
        return spent;
    }

    private int spentIn(UUID player, SkillId skill, SkillCatalogue catalogue) {
        Map<AbilityId, Integer> bought = new LinkedHashMap<>(purchases.of(player, skill));
        int total = 0;
        for (Ability ability : catalogue.abilitiesOf(skill)) {
            Integer level = bought.get(ability.id());
            if (level != null) {
                total += ability.pointsSpentAt(level);
            }
        }
        return total;
    }
}
