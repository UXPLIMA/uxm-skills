package com.uxplima.skills.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.skills.application.port.Players;
import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.source.ItemView;
import org.jspecify.annotations.Nullable;

public final class BukkitPlayers implements Players, Listener {

    private final Server server;
    private final Supplier<Duration> stillnessAfter;

    private final Map<UUID, Long> lastMoved = new ConcurrentHashMap<>();

    private final Map<UUID, BlockRef> lastBlock = new ConcurrentHashMap<>();

    public BukkitPlayers(Server server, Supplier<Duration> stillnessAfter) {
        this.server = Objects.requireNonNull(server, "server");
        this.stillnessAfter = Objects.requireNonNull(stillnessAfter, "stillnessAfter");
    }

    @Override
    public boolean isOnline(UUID player) {
        Objects.requireNonNull(player, "player");
        return server.getPlayer(player) != null;
    }

    @Override
    public Optional<String> nameOf(UUID player) {
        Objects.requireNonNull(player, "player");
        Player online = server.getPlayer(player);
        if (online != null) {
            return Optional.of(online.getName());
        }
        return Optional.ofNullable(server.getOfflinePlayer(player).getName());
    }

    @Override
    public boolean hasPermission(UUID player, String node) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        Player online = server.getPlayer(player);
        return online != null && online.hasPermission(node);
    }

    @Override
    public boolean isStill(UUID player) {
        Objects.requireNonNull(player, "player");
        Duration after = stillnessAfter.get();
        if (after.isZero() || after.isNegative()) {
            return false;
        }
        Long moved = lastMoved.get(player);
        if (moved == null) {
            return false;
        }
        return System.currentTimeMillis() - moved > after.toMillis();
    }

    @Override
    public ItemView heldItem(UUID player) {
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        return online == null
                ? ItemView.nothing()
                : Items.view(online.getInventory().getItemInMainHand());
    }

    @Override
    public List<ItemView> armour(UUID player) {
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        if (online == null) {
            return List.of();
        }
        List<ItemView> worn = new ArrayList<>(4);
        for (@Nullable ItemStack piece : online.getInventory().getArmorContents()) {
            ItemView view = Items.view(piece);
            if (!view.isEmpty()) {
                worn.add(view);
            }
        }
        return List.copyOf(worn);
    }

    @Override
    public Optional<BlockRef> locationOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(lastBlock.get(player));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }
        lastMoved.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
        lastBlock.put(event.getPlayer().getUniqueId(), blockOf(to));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Location at = Objects.requireNonNull(event.getPlayer().getLocation(), "location");
        lastBlock.put(event.getPlayer().getUniqueId(), blockOf(at));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        lastBlock.put(event.getPlayer().getUniqueId(), blockOf(event.getTo()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        lastBlock.put(event.getPlayer().getUniqueId(), blockOf(event.getRespawnLocation()));
    }

    private static BlockRef blockOf(Location at) {
        String world = at.getWorld() == null ? "" : at.getWorld().getName();
        return new BlockRef(world, at.getBlockX(), at.getBlockY(), at.getBlockZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        lastMoved.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastMoved.remove(event.getPlayer().getUniqueId());
        lastBlock.remove(event.getPlayer().getUniqueId());
    }
}
