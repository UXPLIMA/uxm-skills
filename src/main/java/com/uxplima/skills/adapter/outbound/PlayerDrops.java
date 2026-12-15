package com.uxplima.skills.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.skills.application.port.Drops;

public final class PlayerDrops implements Drops {

    private final Server server;

    public PlayerDrops(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public void give(UUID player, String material, int amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(material, "material");
        if (amount < 1) {
            return;
        }
        Player online = server.getPlayer(player);
        Material type = Material.matchMaterial(material);
        if (online == null || type == null || type.isAir()) {
            return;
        }
        online.getWorld().dropItemNaturally(online.getLocation(), new ItemStack(type, amount));
    }
}
