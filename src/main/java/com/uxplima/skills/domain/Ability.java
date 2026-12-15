package com.uxplima.skills.domain;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.expression.Variables;

public record Ability(
        AbilityId id,
        AbilityKind kind,
        Display display,
        boolean enabled,
        int unlockLevel,
        int levelInterval,
        int maximumLevel,
        double baseValue,
        double valuePerLevel,
        Duration cooldown,
        double radius,
        double chance,
        Duration duration,
        double threshold,
        boolean particles,
        boolean sounds,
        Optional<Expression> levelFormula,
        Optional<Expression> valueFormula,
        Set<AbilityId> conflicts,
        long experienceOnUse,
        Duration experienceCooldown,
        Cost cost,
        int pointCost,
        int pointCostPerLevel) {

    public Ability(
            AbilityId id,
            AbilityKind kind,
            Display display,
            boolean enabled,
            int unlockLevel,
            int levelInterval,
            int maximumLevel,
            double baseValue,
            double valuePerLevel,
            Duration cooldown,
            double radius,
            double chance,
            Duration duration,
            double threshold,
            boolean particles,
            boolean sounds,
            Optional<Expression> levelFormula,
            Optional<Expression> valueFormula,
            Set<AbilityId> conflicts,
            long experienceOnUse,
            Duration experienceCooldown,
            Cost cost) {
        this(
                id,
                kind,
                display,
                enabled,
                unlockLevel,
                levelInterval,
                maximumLevel,
                baseValue,
                valuePerLevel,
                cooldown,
                radius,
                chance,
                duration,
                threshold,
                particles,
                sounds,
                levelFormula,
                valueFormula,
                conflicts,
                experienceOnUse,
                experienceCooldown,
                cost,
                1,
                0);
    }

    public static final int LOCKED = 0;

    public record Cost(
            int hunger,
            int durability,
            String item,
            int amount,
            String resource,
            double resourceAmount,
            String currency,
            double money) {

        private static final Cost FREE = new Cost(0, 0, "", 0, "", 0.0d, "", 0.0d);

        public Cost {
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(resource, "resource");
            Objects.requireNonNull(currency, "currency");
            if (hunger < 0 || durability < 0 || amount < 0 || resourceAmount < 0.0d || money < 0.0d) {
                throw new IllegalArgumentException("a cost must not be negative");
            }
            if (!Double.isFinite(money)) {
                throw new IllegalArgumentException("a money cost is a number, got: " + money);
            }
            item = item.trim().toUpperCase(java.util.Locale.ROOT);
            resource = resource.trim().toLowerCase(java.util.Locale.ROOT);
            currency = currency.trim();
        }

        public static Cost free() {
            return FREE;
        }

        public boolean isFree() {
            return hunger == 0
                    && durability == 0
                    && (item.isEmpty() || amount == 0)
                    && !takesResource()
                    && !takesMoney();
        }

        public boolean takesResource() {
            return !resource.isEmpty() && resourceAmount > 0.0d;
        }

        public boolean takesMoney() {
            return !currency.isEmpty() && money > 0.0d;
        }
    }

    public Ability {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(levelFormula, "levelFormula");
        Objects.requireNonNull(valueFormula, "valueFormula");
        Objects.requireNonNull(conflicts, "conflicts");
        Objects.requireNonNull(experienceCooldown, "experienceCooldown");
        Objects.requireNonNull(cost, "cost");
        if (unlockLevel < LevelCurve.FIRST_LEVEL) {
            throw new IllegalArgumentException(
                    "the unlock level of " + id + " must be at least " + LevelCurve.FIRST_LEVEL);
        }
        if (levelInterval < 1) {
            throw new IllegalArgumentException("the level interval of " + id + " must be at least 1");
        }
        if (maximumLevel < 1) {
            throw new IllegalArgumentException("the maximum level of " + id + " must be at least 1");
        }
        if (!Double.isFinite(chance) || chance < 0.0d || chance > 1.0d) {
            throw new IllegalArgumentException("the chance of " + id + " is between 0.0 and 1.0, got: " + chance);
        }
        if (radius < 0.0d || !Double.isFinite(radius)) {
            throw new IllegalArgumentException("the radius of " + id + " must not be negative");
        }
        if (cooldown.isNegative() || duration.isNegative() || experienceCooldown.isNegative()) {
            throw new IllegalArgumentException("no duration of " + id + " may be negative");
        }
        if (experienceOnUse < 0L) {
            throw new IllegalArgumentException("the experience of " + id + " must not be negative");
        }
        if (conflicts.contains(id)) {
            throw new IllegalArgumentException(id + " is declared as conflicting with itself");
        }
        conflicts = Set.copyOf(conflicts);
    }

    public int levelAt(int skillLevel) {
        if (skillLevel < unlockLevel) {
            return LOCKED;
        }
        if (levelFormula.isPresent()) {
            Map<String, Double> values = new HashMap<>();
            values.put(Variables.LEVEL, (double) skillLevel);
            values.put(Variables.SKILL_LEVEL, (double) skillLevel);
            double answer = levelFormula.get().evaluate(values);
            return clamp((int) Math.floor(answer));
        }
        return clamp(1 + (skillLevel - unlockLevel) / levelInterval);
    }

    public double valueAt(int abilityLevel) {
        if (abilityLevel <= LOCKED) {
            return 0.0d;
        }
        int level = Math.min(abilityLevel, maximumLevel);
        if (valueFormula.isPresent()) {
            Map<String, Double> values = new HashMap<>();
            values.put(Variables.LEVEL, (double) level);
            values.put(Variables.ABILITY_LEVEL, (double) level);
            values.put(Variables.BASE, baseValue);
            return valueFormula.get().evaluate(values);
        }
        return baseValue + valuePerLevel * (level - 1);
    }

    public double valueForSkillLevel(int skillLevel) {
        return valueAt(levelAt(skillLevel));
    }

    public boolean isUnlockedAt(int skillLevel) {
        return enabled && levelAt(skillLevel) > LOCKED;
    }

    public int skillLevelFor(int abilityLevel) {
        if (abilityLevel <= LOCKED) {
            return unlockLevel;
        }
        return unlockLevel + (Math.min(abilityLevel, maximumLevel) - 1) * levelInterval;
    }

    private int clamp(int level) {
        return Math.max(LOCKED, Math.min(level, maximumLevel));
    }

    public static final class Builder {

        private AbilityId id = AbilityId.of("test");
        private AbilityKind kind = AbilityKind.DOUBLE_DROP;
        private Display display = Display.of("Ability", "BOOK", 0);
        private boolean enabled = true;
        private int unlockLevel = LevelCurve.FIRST_LEVEL;
        private int levelInterval = 1;
        private int maximumLevel = 1;
        private double baseValue;
        private double valuePerLevel;
        private Duration cooldown = Duration.ZERO;
        private double radius;
        private double chance;
        private Duration duration = Duration.ZERO;
        private double threshold;
        private boolean particles = true;
        private boolean sounds = true;
        private Optional<Expression> levelFormula = Optional.empty();
        private Optional<Expression> valueFormula = Optional.empty();
        private Set<AbilityId> conflicts = Set.of();
        private long experienceOnUse;
        private Duration experienceCooldown = Duration.ZERO;
        private Cost cost = Cost.free();
        private int pointCost = 1;
        private int pointCostPerLevel = 0;

        public Builder() {}

        public Builder id(String value) {
            this.id = AbilityId.of(value);
            return this;
        }

        public Builder id(AbilityId value) {
            this.id = Objects.requireNonNull(value, "id");
            return this;
        }

        public Builder kind(AbilityKind value) {
            this.kind = Objects.requireNonNull(value, "kind");
            return this;
        }

        public Builder display(Display value) {
            this.display = Objects.requireNonNull(value, "display");
            return this;
        }

        public Builder enabled(boolean value) {
            this.enabled = value;
            return this;
        }

        public Builder unlockLevel(int value) {
            this.unlockLevel = value;
            return this;
        }

        public Builder levelInterval(int value) {
            this.levelInterval = value;
            return this;
        }

        public Builder pointCost(int value) {
            this.pointCost = value;
            return this;
        }

        public Builder pointCostPerLevel(int value) {
            this.pointCostPerLevel = value;
            return this;
        }

        public Builder maximumLevel(int value) {
            this.maximumLevel = value;
            return this;
        }

        public Builder baseValue(double value) {
            this.baseValue = value;
            return this;
        }

        public Builder valuePerLevel(double value) {
            this.valuePerLevel = value;
            return this;
        }

        public Builder cooldown(Duration value) {
            this.cooldown = Objects.requireNonNull(value, "cooldown");
            return this;
        }

        public Builder radius(double value) {
            this.radius = value;
            return this;
        }

        public Builder chance(double value) {
            this.chance = value;
            return this;
        }

        public Builder duration(Duration value) {
            this.duration = Objects.requireNonNull(value, "duration");
            return this;
        }

        public Builder threshold(double value) {
            this.threshold = value;
            return this;
        }

        public Builder particles(boolean value) {
            this.particles = value;
            return this;
        }

        public Builder sounds(boolean value) {
            this.sounds = value;
            return this;
        }

        public Builder levelFormula(Expression value) {
            this.levelFormula = Optional.of(value);
            return this;
        }

        public Builder valueFormula(Expression value) {
            this.valueFormula = Optional.of(value);
            return this;
        }

        public Builder conflicts(Set<AbilityId> value) {
            this.conflicts = Set.copyOf(Objects.requireNonNull(value, "conflicts"));
            return this;
        }

        public Builder experienceOnUse(long value) {
            this.experienceOnUse = value;
            return this;
        }

        public Builder experienceCooldown(Duration value) {
            this.experienceCooldown = Objects.requireNonNull(value, "experienceCooldown");
            return this;
        }

        public Builder cost(Cost value) {
            this.cost = Objects.requireNonNull(value, "cost");
            return this;
        }

        public Ability build() {
            return new Ability(
                    id,
                    kind,
                    display,
                    enabled,
                    unlockLevel,
                    levelInterval,
                    maximumLevel,
                    baseValue,
                    valuePerLevel,
                    cooldown,
                    radius,
                    chance,
                    duration,
                    threshold,
                    particles,
                    sounds,
                    levelFormula,
                    valueFormula,
                    conflicts,
                    experienceOnUse,
                    experienceCooldown,
                    cost,
                    pointCost,
                    pointCostPerLevel);
        }
    }

    public int pointCostOf(int abilityLevel) {
        if (abilityLevel < 1) {
            return 0;
        }
        return Math.max(0, pointCost + (Math.min(abilityLevel, maximumLevel) - 1) * pointCostPerLevel);
    }

    public int pointsSpentAt(int abilityLevel) {
        int total = 0;
        for (int at = 1; at <= Math.min(abilityLevel, maximumLevel); at++) {
            total += pointCostOf(at);
        }
        return total;
    }
}
