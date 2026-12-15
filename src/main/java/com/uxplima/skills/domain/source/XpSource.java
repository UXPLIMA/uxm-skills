package com.uxplima.skills.domain.source;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.skills.domain.expression.Expression;

public record XpSource(String id, SourceType type, Match match, Payout payout) {

    public XpSource {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(payout, "payout");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a source needs a name");
        }
    }

    public enum MobTrigger {
        DEATH,

        DAMAGE;

        public static MobTrigger named(String text) {
            return "damage".equalsIgnoreCase(text.trim()) ? DAMAGE : DEATH;
        }
    }

    public record Match(
            Set<String> keys,
            ItemFilter item,
            BlockStates states,
            BlockStates afterStates,
            Optional<String> support,
            Set<String> damageCauses,
            MobTrigger trigger,
            boolean scaleWithHealth) {

        public Match {
            Objects.requireNonNull(keys, "keys");
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(states, "states");
            Objects.requireNonNull(afterStates, "afterStates");
            Objects.requireNonNull(support, "support");
            Objects.requireNonNull(damageCauses, "damageCauses");
            Objects.requireNonNull(trigger, "trigger");
            keys = upper(keys);
            damageCauses = upper(damageCauses);
        }

        public static Match ofKeys(Set<String> keys) {
            return new Match(
                    keys,
                    ItemFilter.any(),
                    BlockStates.none(),
                    BlockStates.none(),
                    Optional.empty(),
                    Set.of(),
                    MobTrigger.DEATH,
                    false);
        }

        public boolean matches(Occurrence occurrence) {
            Objects.requireNonNull(occurrence, "occurrence");
            if (!keys.isEmpty() && !ItemFilterMatching.anyKey(keys, occurrence.key())) {
                return false;
            }
            if (!item.matches(occurrence.item())) {
                return false;
            }
            if (!states.matches(occurrence.states())) {
                return false;
            }
            return damageCauses.isEmpty()
                    || occurrence.damageCause().filter(damageCauses::contains).isPresent();
        }

        private static Set<String> upper(Set<String> names) {
            java.util.Set<String> found = new java.util.LinkedHashSet<>(names.size());
            for (String name : names) {
                found.add(name.trim().toUpperCase(Locale.ROOT));
            }
            return Set.copyOf(found);
        }
    }

    public record Payout(
            double experience,
            double money,
            Optional<Expression> multiplier,
            double chance,
            Duration cooldown,
            double openWaterMultiplier) {

        public Payout {
            Objects.requireNonNull(multiplier, "multiplier");
            Objects.requireNonNull(cooldown, "cooldown");
            if (!Double.isFinite(experience) || experience < 0.0d) {
                throw new IllegalArgumentException("experience must be a finite number at or above zero");
            }
            if (!Double.isFinite(money) || money < 0.0d) {
                throw new IllegalArgumentException("money must be a finite number at or above zero");
            }
            if (!Double.isFinite(chance) || chance < 0.0d || chance > 1.0d) {
                throw new IllegalArgumentException("a chance is between 0.0 and 1.0, got: " + chance);
            }
            if (cooldown.isNegative()) {
                throw new IllegalArgumentException("a cooldown must not be negative");
            }
            if (!Double.isFinite(openWaterMultiplier) || openWaterMultiplier < 0.0d) {
                throw new IllegalArgumentException("an open water multiplier must be a finite number at or above zero");
            }
        }

        public static Payout of(double experience) {
            return new Payout(experience, 0.0d, Optional.empty(), 1.0d, Duration.ZERO, 1.0d);
        }
    }

    public double experienceFor(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        double amount = payout.experience();
        amount *= stateMultiplier(occurrence);
        amount *= healthShare(occurrence);
        amount *= pulseShare(occurrence);
        if (occurrence.openWater()) {
            amount *= payout.openWaterMultiplier();
        }
        return amount;
    }

    public double moneyFor(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        if (payout.money() <= 0.0d) {
            return 0.0d;
        }
        return payout.money() * stateMultiplier(occurrence) * healthShare(occurrence) * pulseShare(occurrence);
    }

    private double stateMultiplier(Occurrence occurrence) {
        if (payout.multiplier().isEmpty()) {
            return 1.0d;
        }
        Map<String, Double> values = new HashMap<>(occurrence.states().numbers());
        values.put("amount", occurrence.amount());
        return payout.multiplier().get().evaluate(values);
    }

    private double healthShare(Occurrence occurrence) {
        if (!match.scaleWithHealth() || occurrence.type() != SourceType.ENTITY_DAMAGE) {
            return 1.0d;
        }
        if (occurrence.maximumHealth() <= 0.0d) {
            return 1.0d;
        }
        return Math.min(1.0d, occurrence.amount() / occurrence.maximumHealth());
    }

    private double pulseShare(Occurrence occurrence) {
        return occurrence.type() == SourceType.MOVEMENT_PULSE ? occurrence.amount() : 1.0d;
    }
}
