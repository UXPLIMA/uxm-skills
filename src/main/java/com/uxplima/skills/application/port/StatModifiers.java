package com.uxplima.skills.application.port;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.domain.StatId;

public interface StatModifiers {

    record Entry(String id, StatId stat, double amount, boolean temporary) {

        public Entry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(stat, "stat");
        }
    }

    List<Entry> of(UUID player, StatId stat);

    java.util.Map<StatId, List<Entry>> of(UUID player, java.util.List<StatId> stats);

    double totalFor(UUID player, StatId stat);

    void add(UUID player, StatId stat, String id, double amount, Duration duration);

    void remove(UUID player, StatId stat, String id);

    void clear(UUID player);
}
