package com.uxplima.skills.domain.antifarm;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class Pressure {

    private static final class Level {
        private double value = 1.0d;
        private long lastSeen;
    }

    private final java.util.function.Supplier<AntiFarmSettings.PressureRule> live;
    private final Map<String, Level> levels = new HashMap<>();

    public Pressure(java.util.function.Supplier<AntiFarmSettings.PressureRule> live) {
        this.live = Objects.requireNonNull(live, "live");
    }

    public Pressure(AntiFarmSettings.PressureRule settings) {
        this(() -> settings);
    }

    private AntiFarmSettings.PressureRule settings() {
        return live.get();
    }

    public double record(String key, long nowMillis) {
        Objects.requireNonNull(key, "key");
        if (!settings().enabled()) {
            return 1.0d;
        }
        Level level = levels.computeIfAbsent(key, ignored -> new Level());
        recover(level, nowMillis);
        level.value = Math.max(settings().floor(), level.value * settings().decayPerEvent());
        level.lastSeen = nowMillis;
        return level.value;
    }

    public double peek(String key, long nowMillis) {
        Objects.requireNonNull(key, "key");
        if (!settings().enabled()) {
            return 1.0d;
        }
        Level level = levels.get(key);
        if (level == null) {
            return 1.0d;
        }
        recover(level, nowMillis);
        level.lastSeen = nowMillis;
        return level.value;
    }

    public int size() {
        return levels.size();
    }

    public void clear() {
        levels.clear();
    }

    private void recover(Level level, long nowMillis) {
        long elapsed = nowMillis - level.lastSeen;
        if (elapsed <= 0L || level.value >= 1.0d) {
            return;
        }
        double share = Math.exp(-((double) elapsed) / settings().recovery().toMillis());
        level.value = 1.0d - (1.0d - level.value) * share;
        if (level.value > 0.9999d) {
            level.value = 1.0d;
        }
    }
}
