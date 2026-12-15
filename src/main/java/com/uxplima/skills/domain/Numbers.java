package com.uxplima.skills.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Numbers {

    private Numbers() {}

    public static String rate(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String plain(double value) {
        if (value == Math.rint(value) && Double.isFinite(value)) {
            return String.valueOf((long) value);
        }
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    public static long asAmount(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("a formula answered " + value + ", which is not an amount");
        }
        double rounded = Math.rint(value);
        if (rounded >= (double) Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }
        return (long) Math.max(0.0d, rounded);
    }
}
