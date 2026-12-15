package com.uxplima.skills.domain.resource;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import com.uxplima.skills.domain.Display;
import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.expression.Variables;

public record Resource(
        ResourceId id,
        Display display,
        boolean enabled,
        Expression maximum,
        Expression regeneration,
        Duration period,
        boolean startsFull) {

    public static final Duration SHORTEST_PERIOD = Duration.ofMillis(200);

    public Resource {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(maximum, "maximum");
        Objects.requireNonNull(regeneration, "regeneration");
        Objects.requireNonNull(period, "period");
        if (period.compareTo(SHORTEST_PERIOD) < 0) {
            throw new IllegalArgumentException("the resource " + id + " regenerates every " + period.toMillis()
                    + " ms, and the shortest period is " + SHORTEST_PERIOD.toMillis() + " ms");
        }
    }

    public double maximumFor(int totalLevel) {
        return Math.max(0.0d, evaluate(maximum, totalLevel));
    }

    public double regenerationFor(int totalLevel) {
        return Math.max(0.0d, evaluate(regeneration, totalLevel));
    }

    public double startingAmount(int totalLevel) {
        return startsFull ? maximumFor(totalLevel) : 0.0d;
    }

    private static double evaluate(Expression expression, int totalLevel) {
        double level = totalLevel;
        return expression.evaluate(Map.of(
                Variables.TOTAL_LEVEL, level,
                Variables.LEVEL, level));
    }
}
