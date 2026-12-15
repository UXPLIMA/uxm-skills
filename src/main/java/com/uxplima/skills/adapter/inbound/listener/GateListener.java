package com.uxplima.skills.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.skills.application.CheckGates;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.uxmlib.content.ContentNames;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class GateListener implements Listener {

    private final CheckGates gates;
    private final Messages messages;

    public GateListener(CheckGates gates, Messages messages) {
        this.gates = Objects.requireNonNull(gates, "gates");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!gates.anyGates() || !(event.getDamager() instanceof Player player)) {
            return;
        }
        if (refuseItem(player, player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!gates.anyGates()) {
            return;
        }
        if (refuseItem(event.getPlayer(), event.getItemInHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!gates.anyGates()) {
            return;
        }
        Player player = event.getPlayer();
        if (refuseItem(player, player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
            return;
        }
        Optional<CheckGates.Refusal> refused =
                gates.refusesBlock(player.getUniqueId(), ContentNames.upperOf(event.getBlock()));
        if (refused.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        messages.send(
                player,
                Keys.GATE_BLOCK,
                Text.placeholder("skill", refused.get().skill().display().name().in(messages.localeOf(player))));
    }

    private boolean refuseItem(Player player, ItemStack held) {
        if (held.getType().isAir()) {
            return false;
        }
        Optional<CheckGates.Refusal> refused = gates.refusesItem(player.getUniqueId(), ContentNames.upperOf(held));
        if (refused.isEmpty()) {
            return false;
        }
        CheckGates.Refusal refusal = refused.get();
        messages.send(
                player,
                Keys.GATE_ITEM,
                Text.placeholder("skill", refusal.skill().display().name().in(messages.localeOf(player))),
                Text.placeholder("skill_level", String.valueOf(refusal.needed())),
                Text.placeholder("held", String.valueOf(refusal.held())));
        return true;
    }
}
