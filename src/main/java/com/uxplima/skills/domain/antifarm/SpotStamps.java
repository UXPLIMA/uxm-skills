package com.uxplima.skills.domain.antifarm;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.BlockRef;

public final class SpotStamps {

    private final int limit;

    private final LinkedHashMap<BlockRef, Long> stamps = new LinkedHashMap<>(16, 0.75f, true);

    public SpotStamps(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("at least one stamp must be remembered, got: " + limit);
        }
        this.limit = limit;
    }

    public void stamp(BlockRef where, long nowMillis) {
        Objects.requireNonNull(where, "where");
        stamps.put(where, nowMillis);
        evictOldest();
    }

    public boolean isStamped(BlockRef where, long nowMillis, long lifetimeMillis) {
        return ageOf(where, nowMillis, lifetimeMillis).isPresent();
    }

    public Optional<Long> ageOf(BlockRef where, long nowMillis, long lifetimeMillis) {
        Objects.requireNonNull(where, "where");
        Long at = stamps.get(where);
        if (at == null) {
            return Optional.empty();
        }
        long age = nowMillis - at;
        if (age > lifetimeMillis) {
            stamps.remove(where);
            return Optional.empty();
        }
        return Optional.of(Math.max(0L, age));
    }

    public void clear(BlockRef where) {
        Objects.requireNonNull(where, "where");
        stamps.remove(where);
    }

    public int size() {
        return stamps.size();
    }

    public void clear() {
        stamps.clear();
    }

    private void evictOldest() {
        if (stamps.size() <= limit) {
            return;
        }
        Iterator<Map.Entry<BlockRef, Long>> oldest = stamps.entrySet().iterator();
        while (stamps.size() > limit && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
        }
    }
}
