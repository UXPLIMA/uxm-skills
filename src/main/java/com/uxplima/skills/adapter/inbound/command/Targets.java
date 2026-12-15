package com.uxplima.skills.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;

final class Targets {

    private Targets() {}

    static Optional<UUID> idOf(Server server, String name) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(name, "name");
        Player online = server.getPlayerExact(name);
        if (online != null) {
            return Optional.of(online.getUniqueId());
        }
        OfflinePlayer cached = server.getOfflinePlayerIfCached(name);
        return Optional.ofNullable(cached).map(OfflinePlayer::getUniqueId);
    }
}
