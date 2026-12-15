package com.uxplima.skills.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.entity.Arrow;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityAirChangeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;

import com.uxplima.skills.application.AbilityUse;
import com.uxplima.skills.domain.AbilityKind;

public final class PlayerAbilities implements Listener {

    private static final float BASE_WALK_SPEED = 0.2f;

    private final AbilityUse abilities;
    private final Brewers brewers;

    public PlayerAbilities(AbilityUse abilities, Brewers brewers) {
        this.abilities = Objects.requireNonNull(abilities, "abilities");
        this.brewers = Objects.requireNonNull(brewers, "brewers");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSprint(PlayerToggleSprintEvent event) {
        Player player = event.getPlayer();
        double bonus = 0.0d;
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.SWIFT)) {
            bonus += Math.max(0.0d, active.value());
        }
        if (bonus <= 0.0d) {
            return;
        }
        player.setWalkSpeed(event.isSprinting() ? (float) (BASE_WALK_SPEED * (1.0d + bonus)) : BASE_WALK_SPEED);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAir(EntityAirChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        int before = player.getRemainingAir();
        if (event.getAmount() >= before) {
            return;
        }
        double share = 0.0d;
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.DEEP_LUNGS)) {
            share += Math.max(0.0d, active.value());
        }
        if (share <= 0.0d) {
            return;
        }
        int lost = before - event.getAmount();
        event.setAmount(before - (int) Math.max(1L, Math.round(lost / (1.0d + share))));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        if (event.getState() == PlayerFishEvent.State.FISHING) {
            for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.QUICK_BITE)) {
                double share = Math.max(0.0d, Math.min(0.9d, active.value()));
                event.getHook().setWaitTime((int) (event.getHook().getMinWaitTime() * (1.0d - share)), (int)
                        (event.getHook().getMaxWaitTime() * (1.0d - share)));
            }
            return;
        }
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item caught)) {
            return;
        }
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.TREASURE_HUNTER)) {
            if (roll() >= active.value() || !abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            caught.getWorld()
                    .dropItemNaturally(
                            caught.getLocation(), caught.getItemStack().clone());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArrowLands(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow) || !(arrow.getShooter() instanceof Player shooter)) {
            return;
        }
        for (AbilityUse.Active active : abilities.activeAnywhere(shooter.getUniqueId(), AbilityKind.ARROW_RETRIEVAL)) {
            if (roll() >= active.value()
                    || !roomForAnArrow(shooter)
                    || !abilities.take(shooter.getUniqueId(), active)) {
                continue;
            }
            shooter.getInventory().addItem(new ItemStack(org.bukkit.Material.ARROW, 1));
            arrow.remove();
            return;
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        if (!(event.getItem().getItemMeta() instanceof PotionMeta potion)) {
            return;
        }
        Player player = event.getPlayer();
        double share = 0.0d;
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.POTION_MASTER)) {
            share += Math.max(0.0d, active.value());
        }
        if (share <= 0.0d) {
            return;
        }
        double factor = 1.0d + share;
        ItemStack longer = event.getItem().clone();
        longer.editMeta(PotionMeta.class, meta -> {
            for (PotionEffect effect : potion.getCustomEffects()) {
                meta.addCustomEffect(effect.withDuration((int) (effect.getDuration() * factor)), true);
            }
        });
        event.setItem(longer);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        java.util.Optional<java.util.UUID> brewer =
                brewers.peek(event.getBlock().getLocation());
        if (brewer.isEmpty()) {
            return;
        }
        ItemStack ingredient = event.getContents().getIngredient();
        if (ingredient == null || ingredient.getType().isAir()) {
            return;
        }
        for (AbilityUse.Active active : abilities.activeAnywhere(brewer.get(), AbilityKind.FRUGAL_BREWER)) {
            if (roll() >= active.value() || !abilities.take(brewer.get(), active)) {
                continue;
            }
            ItemStack kept = ingredient.clone();
            kept.setAmount(1);
            event.getBlock()
                    .getWorld()
                    .dropItemNaturally(event.getBlock().getLocation().add(0.5, 1.0, 0.5), kept);
            return;
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        double share = 0.0d;
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.ARCANE_SAVING)) {
            share += Math.max(0.0d, active.value());
        }
        if (share <= 0.0d) {
            return;
        }
        int cost = (int) Math.max(1.0d, event.getExpLevelCost() * (1.0d - Math.min(0.9d, share)));
        event.setExpLevelCost(cost);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAnvil(PrepareAnvilEvent event) {
        if (event.getViewers().isEmpty() || !(event.getViewers().get(0) instanceof Player player)) {
            return;
        }
        double share = 0.0d;
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.ANVIL_SAVING)) {
            share += Math.max(0.0d, active.value());
        }
        if (share <= 0.0d) {
            return;
        }
        int cost = (int) Math.max(1.0d, event.getView().getRepairCost() * (1.0d - Math.min(0.9d, share)));
        event.getView().setRepairCost(cost);
    }

    private static double roll() {
        return ThreadLocalRandom.current().nextDouble();
    }

    public static List<AbilityKind> kinds() {
        return List.of(
                AbilityKind.SWIFT,
                AbilityKind.DEEP_LUNGS,
                AbilityKind.QUICK_BITE,
                AbilityKind.TREASURE_HUNTER,
                AbilityKind.ARROW_RETRIEVAL,
                AbilityKind.POTION_MASTER,
                AbilityKind.FRUGAL_BREWER,
                AbilityKind.ARCANE_SAVING,
                AbilityKind.ANVIL_SAVING);
    }

    private static boolean roomForAnArrow(Player shooter) {
        for (ItemStack slot : shooter.getInventory().getStorageContents()) {
            if (slot == null || slot.getType() == org.bukkit.Material.AIR) {
                return true;
            }
            if (slot.getType() == org.bukkit.Material.ARROW
                    && slot.getAmount() < slot.getType().getMaxStackSize()
                    && !slot.hasItemMeta()) {
                return true;
            }
        }
        return false;
    }
}
