package com.uxplima.skills.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

import com.uxplima.skills.adapter.inbound.Awards;
import com.uxplima.skills.adapter.outbound.Items;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceType;
import com.uxplima.uxmlib.content.ContentNames;

public final class CraftListener implements Listener {

    private final Awards awards;
    private final Brewers brewers;

    public CraftListener(Awards awards, Brewers brewers) {
        this.awards = Objects.requireNonNull(awards, "awards");
        this.brewers = Objects.requireNonNull(brewers, "brewers");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || event.getCaught() == null) {
            return;
        }
        ItemStack caught = event.getCaught() instanceof org.bukkit.entity.Item item ? item.getItemStack() : null;
        String key = caught == null ? "AIR" : ContentNames.of(caught);
        Occurrence occurrence = Occurrence.of(SourceType.FISHING, key)
                .withItem(Items.view(caught))
                .inOpenWater(event.getHook().isInOpenWater());
        awards.award(event.getPlayer().getUniqueId(), occurrence, Optional.empty(), Optional.empty());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        java.util.Optional<UUID> found = brewers.take(event.getBlock().getLocation());
        if (found.isEmpty()) {
            return;
        }
        UUID brewer = found.get();
        ItemStack ingredient = event.getContents().getIngredient();
        Occurrence occurrence = Occurrence.of(
                        SourceType.BREWING, ingredient == null ? "AIR" : ContentNames.of(ingredient))
                .withItem(Items.view(ingredient));
        awards.award(brewer, occurrence, Optional.of(Blocks.refOf(event.getBlock())), Optional.empty());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        Occurrence occurrence = Occurrence.of(SourceType.ENCHANTING, ContentNames.upperOf(event.getItem()))
                .withItem(Items.view(event.getItem()))
                .withAmount(event.getExpLevelCost());
        awards.award(
                event.getEnchanter().getUniqueId(),
                occurrence,
                Optional.of(Blocks.refOf(event.getEnchantBlock())),
                Optional.empty());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        InventoryType type = event.getInventory().getType();
        if (type == InventoryType.BREWING) {
            rememberBrewer(event, player);
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir() || !isResultSlot(event)) {
            return;
        }
        if (type == InventoryType.ANVIL) {
            payAnvil(event, player, result);
            return;
        }
        if (type == InventoryType.GRINDSTONE) {
            Occurrence occurrence = Occurrence.of(SourceType.GRINDSTONE_USE, ContentNames.upperOf(result))
                    .withItem(Items.view(result));
            awards.award(player.getUniqueId(), occurrence, Optional.empty(), Optional.empty());
        }
    }

    private void payAnvil(InventoryClickEvent event, Player player, ItemStack result) {
        int cost = event.getView() instanceof AnvilView anvil ? anvil.getRepairCost() : 1;
        Occurrence occurrence = Occurrence.of(SourceType.ANVIL_USE, ContentNames.upperOf(result))
                .withItem(Items.view(result))
                .withAmount(Math.max(1, cost));
        awards.award(player.getUniqueId(), occurrence, Optional.empty(), Optional.empty());
    }

    private void rememberBrewer(InventoryClickEvent event, Player player) {
        Location stand = event.getInventory().getLocation();
        if (stand != null) {
            brewers.touched(stand, player.getUniqueId());
        }
    }

    private static boolean isResultSlot(InventoryClickEvent event) {
        return event.getRawSlot() == event.getInventory().getSize() - 1
                && event.getClickedInventory() != null
                && event.getClickedInventory().equals(event.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Occurrence occurrence = Occurrence.of(SourceType.ITEM_CONSUME, ContentNames.upperOf(event.getItem()))
                .withItem(Items.view(event.getItem()));
        awards.award(event.getPlayer().getUniqueId(), occurrence, Optional.empty(), Optional.empty());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSplash(PotionSplashEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player thrower)) {
            return;
        }
        long players = event.getAffectedEntities().stream()
                .filter(hit -> hit instanceof Player && !hit.equals(thrower))
                .count();
        if (players == 0L) {
            return;
        }
        Occurrence occurrence = Occurrence.of(
                        SourceType.POTION_SPLASH,
                        event.getPotion().getItem().getType().name())
                .withItem(Items.view(event.getPotion().getItem()))
                .withAmount((double) players);
        awards.award(thrower.getUniqueId(), occurrence, Optional.empty(), Optional.empty());
    }
}
