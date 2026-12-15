package com.uxplima.skills.domain;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public enum CurvePreset {
    LINEAR("base * level", 120.0d),

    QUADRATIC("base * level ^ 1.6", 60.0d),

    SLOW_LATE("base * level * (1 + ln(level) / 3)", 90.0d);

    private final String formula;
    private final double defaultBase;

    CurvePreset(String formula, double defaultBase) {
        this.formula = formula;
        this.defaultBase = defaultBase;
    }

    public static Optional<CurvePreset> named(String text) {
        String wanted = text.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        for (CurvePreset preset : values()) {
            if (preset.name().toLowerCase(Locale.ROOT).equals(wanted)) {
                return Optional.of(preset);
            }
        }
        return Optional.empty();
    }

    public String formula() {
        return formula;
    }

    public LevelSeries series(double base) {
        return LevelSeries.of(formula, Map.of("base", base));
    }

    public LevelSeries series() {
        return series(defaultBase);
    }

    public double defaultBase() {
        return defaultBase;
    }

    public java.util.List<Sample> samples(int maximumLevel, int... at) {
        LevelCurve curve = LevelCurve.of(Math.max(1, maximumLevel), series());
        java.util.List<Sample> found = new java.util.ArrayList<>();
        for (int level : at) {
            if (level >= 1 && level <= curve.maximumLevel()) {
                found.add(new Sample(level, curve.costOf(level), curve.totalFor(level)));
            }
        }
        return java.util.List.copyOf(found);
    }

    public record Sample(int level, long cost, long total) {}
}
