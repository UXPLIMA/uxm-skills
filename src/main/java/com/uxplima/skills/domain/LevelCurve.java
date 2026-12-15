package com.uxplima.skills.domain;

import java.util.Arrays;
import java.util.Objects;

public final class LevelCurve {

    public static final int FIRST_LEVEL = 1;

    public static final int LEVEL_CEILING = 10_000;

    private final int maximumLevel;
    private final LevelSeries costs;

    private final long[] totals;

    private LevelCurve(int maximumLevel, LevelSeries costs, long[] totals) {
        this.maximumLevel = maximumLevel;
        this.costs = costs;
        this.totals = totals;
    }

    public static LevelCurve of(int maximumLevel, LevelSeries costs) {
        Objects.requireNonNull(costs, "costs");
        if (maximumLevel < 2 || maximumLevel > LEVEL_CEILING) {
            throw new IllegalArgumentException(
                    "maximum-level must be between 2 and " + LEVEL_CEILING + ", got: " + maximumLevel);
        }
        long[] totals = new long[maximumLevel];
        for (int level = FIRST_LEVEL; level < maximumLevel; level++) {
            long step = Math.max(1L, Numbers.asAmount(costs.valueAt(level)));
            try {
                totals[level] = Math.addExact(totals[level - 1], step);
            } catch (ArithmeticException tooLarge) {
                throw new IllegalArgumentException(
                        "the curve \"" + costs.written() + "\" overflows at level " + (level + 1)
                                + "; lower it or lower maximum-level",
                        tooLarge);
            }
        }
        return new LevelCurve(maximumLevel, costs, totals);
    }

    public int maximumLevel() {
        return maximumLevel;
    }

    public LevelSeries costs() {
        return costs;
    }

    public long costOf(int level) {
        requireLevel(level);
        if (level == maximumLevel) {
            return 0L;
        }
        return totals[level] - totals[level - 1];
    }

    public long totalFor(int level) {
        requireLevel(level);
        return totals[level - 1];
    }

    public long maximumTotal() {
        return totals[maximumLevel - 1];
    }

    public int levelFor(long total) {
        if (total < 0L) {
            throw new IllegalArgumentException("a total must not be negative, got: " + total);
        }
        int found = Arrays.binarySearch(totals, total);
        if (found >= 0) {
            return found + 1;
        }
        return -found - 1;
    }

    public long progressInto(long total) {
        int level = levelFor(total);
        if (level == maximumLevel) {
            return 0L;
        }
        return total - totals[level - 1];
    }

    public long remainingToNext(long total) {
        int level = levelFor(total);
        if (level == maximumLevel) {
            return 0L;
        }
        return totals[level] - total;
    }

    public double fractionInto(long total) {
        int level = levelFor(total);
        if (level == maximumLevel) {
            return 1.0d;
        }
        return (double) progressInto(total) / (double) costOf(level);
    }

    private void requireLevel(int level) {
        if (level < FIRST_LEVEL || level > maximumLevel) {
            throw new IllegalArgumentException(
                    "a level must be between " + FIRST_LEVEL + " and " + maximumLevel + ", got: " + level);
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LevelCurve curve
                && maximumLevel == curve.maximumLevel
                && Arrays.equals(totals, curve.totals);
    }

    @Override
    public int hashCode() {
        return 31 * maximumLevel + Arrays.hashCode(totals);
    }

    @Override
    public String toString() {
        return "LevelCurve[maximumLevel=" + maximumLevel + ", costs=" + costs.written() + "]";
    }
}
