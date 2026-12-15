package com.uxplima.skills.adapter.inbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class Awards {

    @FunctionalInterface
    public interface Paying {

        void award(UUID player, Occurrence occurrence, Optional<BlockRef> where, Optional<UUID> mob);
    }

    private final Paying paying;
    private final Scheduler scheduler;

    public Awards(Paying paying, Scheduler scheduler) {
        this.paying = Objects.requireNonNull(paying, "paying");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void award(UUID player, Occurrence occurrence, Optional<BlockRef> where, Optional<UUID> mob) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(mob, "mob");
        award(player, occurrence, where, mob, () -> {});
    }

    public void award(
            UUID player, Occurrence occurrence, Optional<BlockRef> where, Optional<UUID> mob, Runnable after) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(mob, "mob");
        Objects.requireNonNull(after, "after");
        scheduler.async(() -> {
            try {
                paying.award(player, occurrence, where, mob);
            } finally {
                after.run();
            }
        });
    }
}
