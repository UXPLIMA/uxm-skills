package com.uxplima.skills.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;

public final class Brewers {

    private final Map<Location, UUID> byStand = new ConcurrentHashMap<>();

    public void touched(Location stand, UUID player) {
        Objects.requireNonNull(stand, "stand");
        Objects.requireNonNull(player, "player");
        byStand.put(stand, player);
    }

    public Optional<UUID> take(Location stand) {
        Objects.requireNonNull(stand, "stand");
        return Optional.ofNullable(byStand.remove(stand));
    }

    public Optional<UUID> peek(Location stand) {
        Objects.requireNonNull(stand, "stand");
        return Optional.ofNullable(byStand.get(stand));
    }

    public int tracked() {
        return byStand.size();
    }
}
