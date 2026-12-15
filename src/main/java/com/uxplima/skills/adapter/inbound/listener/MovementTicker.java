package com.uxplima.skills.adapter.inbound.listener;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.GameMode;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.skills.adapter.inbound.Awards;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceCatalogue;
import com.uxplima.skills.domain.source.SourceType;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class MovementTicker implements AutoCloseable {

    private final Server server;
    private final Scheduler scheduler;
    private final Awards awards;
    private final SourceCatalogue.Lookup sources;

    private final Map<UUID, Long> lastPulse = new ConcurrentHashMap<>();

    private final TaskHandle task;

    public MovementTicker(
            Server server,
            Scheduler scheduler,
            Awards awards,
            SourceCatalogue.Lookup sources,
            Supplier<Duration> interval) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.awards = Objects.requireNonNull(awards, "awards");
        this.sources = Objects.requireNonNull(sources, "sources");
        Duration period = Objects.requireNonNull(interval, "interval").get();
        this.task = scheduler.globalTimer(period, period, handle -> pulse());
    }

    private void pulse() {
        if (!sources.current().handles(SourceType.MOVEMENT_PULSE)) {
            return;
        }
        for (Player player : server.getOnlinePlayers()) {
            scheduler.entity(player, () -> payFor(player));
        }
    }

    private void payFor(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        String motion = motionOf(player);
        if (motion == null) {
            lastPulse.remove(player.getUniqueId());
            return;
        }
        long now = System.currentTimeMillis();
        Long previous = lastPulse.put(player.getUniqueId(), now);
        if (previous == null) {
            return;
        }
        double seconds = (now - previous) / 1000.0d;
        if (seconds <= 0.0d) {
            return;
        }
        Occurrence occurrence = Occurrence.of(SourceType.MOVEMENT_PULSE, motion).withAmount(seconds);
        awards.award(player.getUniqueId(), occurrence, Optional.empty(), Optional.empty());
    }

    private static @org.jspecify.annotations.Nullable String motionOf(Player player) {
        if (player.isSwimming()) {
            return "SWIMMING";
        }
        if (player.isClimbing()) {
            return "CLIMBING";
        }
        if (player.isGliding()) {
            return "AIRBORNE";
        }
        return player.isSprinting() ? "SPRINTING" : null;
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        lastPulse.remove(player);
    }

    public MovementTicker again(Supplier<Duration> interval) {
        return new MovementTicker(server, scheduler, awards, sources, interval);
    }

    @Override
    public void close() {
        task.cancel();
    }
}
