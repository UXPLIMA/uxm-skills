package com.uxplima.skills.domain.antifarm;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.skills.domain.BlockRef;

public final class HeatMap {

    private record Cube(String world, int x, int y, int z) {}

    private static final class Visits {
        private int count;
        private long lastSeen;
    }

    private final java.util.function.Supplier<AntiFarmSettings.Heat> live;

    private final LinkedHashMap<Cube, Visits> cubes = new LinkedHashMap<>(16, 0.75f, true);

    public HeatMap(java.util.function.Supplier<AntiFarmSettings.Heat> live) {
        this.live = Objects.requireNonNull(live, "live");
    }

    public HeatMap(AntiFarmSettings.Heat settings) {
        this(() -> settings);
    }

    private AntiFarmSettings.Heat settings() {
        return live.get();
    }

    public double record(BlockRef where, long nowMillis) {
        Objects.requireNonNull(where, "where");
        if (!settings().enabled()) {
            return 1.0d;
        }
        Visits visits = cubes.computeIfAbsent(cubeOf(where), ignored -> new Visits());
        if (visits.count > 0
                && nowMillis - visits.lastSeen > settings().lifetime().toMillis()) {
            visits.count = 0;
        }
        visits.count++;
        visits.lastSeen = nowMillis;
        evictOldest();
        return factorFor(visits.count);
    }

    public double peek(BlockRef where, long nowMillis) {
        Objects.requireNonNull(where, "where");
        if (!settings().enabled()) {
            return 1.0d;
        }
        Visits visits = cubes.get(cubeOf(where));
        if (visits == null
                || nowMillis - visits.lastSeen > settings().lifetime().toMillis()) {
            return 1.0d;
        }
        return factorFor(visits.count);
    }

    public int size() {
        return cubes.size();
    }

    public void clear() {
        cubes.clear();
    }

    private double factorFor(int count) {
        int over = count - settings().freeRepeats();
        if (over <= 0) {
            return 1.0d;
        }
        return Math.max(settings().floor(), Math.pow(settings().decayPerRepeat(), over));
    }

    private void evictOldest() {
        if (cubes.size() <= settings().cubesPerPlayer()) {
            return;
        }
        Iterator<Map.Entry<Cube, Visits>> oldest = cubes.entrySet().iterator();
        while (cubes.size() > settings().cubesPerPlayer() && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
        }
    }

    private Cube cubeOf(BlockRef where) {
        int size = settings().cubeSize();
        return new Cube(
                where.world(),
                Math.floorDiv(where.x(), size),
                Math.floorDiv(where.y(), size),
                Math.floorDiv(where.z(), size));
    }
}
