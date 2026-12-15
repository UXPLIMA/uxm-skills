package com.uxplima.skills.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import com.uxplima.skills.adapter.outbound.economy.SkillsWallet;
import com.uxplima.skills.application.port.AbilityCosts;
import com.uxplima.skills.application.port.ResourcePools;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.resource.ResourceId;
import org.jspecify.annotations.Nullable;

public final class PlayerAbilityCosts implements AbilityCosts {

    private final Server server;

    private final ResourcePools pools;

    private final SkillsWallet wallet;

    public PlayerAbilityCosts(Server server, ResourcePools pools, SkillsWallet wallet) {
        this.server = Objects.requireNonNull(server, "server");
        this.pools = Objects.requireNonNull(pools, "pools");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
    }

    @Override
    public boolean charge(UUID player, Ability.Cost cost) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(cost, "cost");
        if (cost.isFree()) {
            return true;
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return false;
        }
        if (!canAfford(online, cost) || !canAffordResource(player, cost) || !canAffordMoney(online, cost)) {
            return false;
        }
        if (!takeItem(online, cost)) {
            return false;
        }
        if (!takeMoney(online, cost)) {
            giveItemBack(online, cost);
            return false;
        }
        take(online, cost);
        takeResource(player, cost);
        return true;
    }

    private boolean canAffordResource(UUID player, Ability.Cost cost) {
        return !cost.takesResource() || pools.canPay(player, ResourceId.of(cost.resource()), cost.resourceAmount());
    }

    private void takeResource(UUID player, Ability.Cost cost) {
        if (cost.takesResource()) {
            pools.spend(player, ResourceId.of(cost.resource()), cost.resourceAmount());
        }
    }

    private boolean canAffordMoney(Player player, Ability.Cost cost) {
        return !cost.takesMoney() || wallet.canAfford(player, cost.currency(), cost.money());
    }

    private boolean takeMoney(Player player, Ability.Cost cost) {
        return !cost.takesMoney() || wallet.withdraw(player, cost.currency(), cost.money());
    }

    private static boolean canAfford(Player player, Ability.Cost cost) {
        if (player.getFoodLevel() < cost.hunger()) {
            return false;
        }
        if (cost.durability() > 0 && !hasDurability(player.getInventory().getItemInMainHand(), cost.durability())) {
            return false;
        }
        if (cost.item().isEmpty() || cost.amount() <= 0) {
            return true;
        }
        Material material = Material.matchMaterial(cost.item());
        return material != null && player.getInventory().containsAtLeast(new ItemStack(material), cost.amount());
    }

    private static void take(Player player, Ability.Cost cost) {
        if (cost.hunger() > 0) {
            player.setFoodLevel(Math.max(0, player.getFoodLevel() - cost.hunger()));
        }
        if (cost.durability() > 0) {
            player.getInventory()
                    .getItemInMainHand()
                    .editMeta(Damageable.class, meta -> meta.setDamage(meta.getDamage() + cost.durability()));
        }
    }

    private static boolean takeItem(Player player, Ability.Cost cost) {
        Material material = itemOf(cost);
        if (material == null) {
            return true;
        }
        int missing = player.getInventory().removeItem(new ItemStack(material, cost.amount())).values().stream()
                .mapToInt(ItemStack::getAmount)
                .sum();
        if (missing > 0 && missing < cost.amount()) {
            player.getInventory().addItem(new ItemStack(material, cost.amount() - missing));
        }
        return missing == 0;
    }

    private static void giveItemBack(Player player, Ability.Cost cost) {
        Material material = itemOf(cost);
        if (material != null) {
            player.getInventory().addItem(new ItemStack(material, cost.amount()));
        }
    }

    private static @Nullable Material itemOf(Ability.Cost cost) {
        if (cost.item().isEmpty() || cost.amount() <= 0) {
            return null;
        }
        return Material.matchMaterial(cost.item());
    }

    private static boolean hasDurability(ItemStack held, int wanted) {
        if (held.getType().getMaxDurability() <= 0 || !held.hasItemMeta()) {
            return false;
        }
        if (!(held.getItemMeta() instanceof Damageable damageable)) {
            return false;
        }
        return held.getType().getMaxDurability() - damageable.getDamage() > wanted;
    }
}
