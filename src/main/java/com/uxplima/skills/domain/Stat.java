package com.uxplima.skills.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.expression.Variables;

public record Stat(StatId id, Display display, boolean enabled, LevelSeries value, List<TraitLink> traits) {

    public Stat {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(traits, "traits");
        traits = List.copyOf(traits);
    }

    public record TraitLink(Trait trait, double weight, boolean enabled, Optional<Expression> formula) {

        public TraitLink {
            Objects.requireNonNull(trait, "trait");
            Objects.requireNonNull(formula, "formula");
            if (!Double.isFinite(weight)) {
                throw new IllegalArgumentException("the weight of trait " + trait + " must be a finite number");
            }
        }

        public static TraitLink linear(Trait trait, double weight) {
            return new TraitLink(trait, weight, true, Optional.empty());
        }

        public double contribution(double statValue) {
            if (!enabled) {
                return trait.neutral();
            }
            if (formula.isPresent()) {
                Map<String, Double> values = new HashMap<>();
                values.put(Variables.BASE, statValue);
                values.put(Variables.LEVEL, statValue);
                return formula.get().evaluate(values);
            }
            return switch (trait.scale()) {
                case FACTOR -> 1.0d + weight * statValue;
                case CHANCE, FLAT -> weight * statValue;
            };
        }
    }

    public double valueAt(int points) {
        if (points < 0) {
            throw new IllegalArgumentException("a stat's points must not be negative, got: " + points);
        }
        if (points == 0) {
            return 0.0d;
        }
        return value.valueAt(points);
    }

    public boolean drives(Trait trait) {
        return traits.stream().anyMatch(link -> link.trait() == trait);
    }
}
