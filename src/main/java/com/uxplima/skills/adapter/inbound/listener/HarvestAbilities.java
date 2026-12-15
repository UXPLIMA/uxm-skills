package com.uxplima.skills.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.skills.adapter.outbound.Items;
import com.uxplima.skills.application.AbilityUse;
import com.uxplima.skills.domain.AbilityKind;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceType;

public final class HarvestAbilities implements Listener {

    private static final int SEARCH_LIMIT = 512;

    private static final int[][] AROUND = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1},
        {1, 1, 0}, {1, -1, 0}, {-1, 1, 0}, {-1, -1, 0}, {0, 1, 1}, {0, 1, -1},
        {0, -1, 1}, {0, -1, -1}, {1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1}
    };

    private final AbilityUse abilities;

    private final Set<org.bukkit.Location> breaking = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public HarvestAbilities(AbilityUse abilities) {
        this.abilities = Objects.requireNonNull(abilities, "abilities");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (breaking.contains(block.getLocation())) {
            return;
        }
        Player player = event.getPlayer();
        Occurrence occurrence = Occurrence.of(SourceType.BLOCK_BREAK, Blocks.materialOf(block))
                .withStates(Blocks.statesOf(block.getBlockData()))
                .withItem(Items.view(player.getInventory().getItemInMainHand()));

        doubleDrop(player, block, occurrence);
        toolSaving(player, occurrence);
        spread(player, block, occurrence, AbilityKind.VEIN_MINER, true);
        spread(player, block, occurrence, AbilityKind.TREE_FELLER, true);
        spread(player, block, occurrence, AbilityKind.WIDE_DIG, false);
        replant(player, block, occurrence);
    }

    private void doubleDrop(Player player, Block block, Occurrence occurrence) {
        for (AbilityUse.Active active :
                abilities.activeFor(player.getUniqueId(), occurrence, AbilityKind.DOUBLE_DROP)) {
            if (roll() >= active.value() || !abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            for (ItemStack drop : block.getDrops(player.getInventory().getItemInMainHand(), player)) {
                block.getWorld().dropItemNaturally(block.getLocation(), drop);
            }
        }
    }

    private void toolSaving(Player player, Occurrence occurrence) {
        for (AbilityUse.Active active :
                abilities.activeFor(player.getUniqueId(), occurrence, AbilityKind.TOOL_SAVING)) {
            if (roll() >= active.value() || !abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            ItemStack held = player.getInventory().getItemInMainHand();
            held.editMeta(org.bukkit.inventory.meta.Damageable.class, meta -> {
                if (meta.hasDamage()) {
                    meta.setDamage(Math.max(0, meta.getDamage() - 1));
                }
            });
        }
    }

    private void spread(Player player, Block block, Occurrence occurrence, AbilityKind kind, boolean sameMaterial) {
        for (AbilityUse.Active active : abilities.activeFor(player.getUniqueId(), occurrence, kind)) {
            int limit = (int) Math.min(SEARCH_LIMIT, Math.max(0.0d, active.value()));
            if (limit <= 0 || !abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            for (Block found : joinedTo(block, limit, sameMaterial)) {
                breakIt(player, found);
            }
        }
    }

    private void replant(Player player, Block block, Occurrence occurrence) {
        for (AbilityUse.Active active :
                abilities.activeFor(player.getUniqueId(), occurrence, AbilityKind.AUTO_REPLANT)) {
            if (roll() >= active.value() || !abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            Material crop = block.getType();
            block.getWorld().getBlockAt(block.getLocation()).setType(crop, false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player breeder)) {
            return;
        }
        Occurrence occurrence = Occurrence.of(
                SourceType.BLOCK_COLLECT, event.getEntity().getType().name());
        for (AbilityUse.Active active :
                abilities.activeFor(breeder.getUniqueId(), occurrence, AbilityKind.HERD_MASTER)) {
            if (roll() >= active.value() || !abilities.take(breeder.getUniqueId(), active)) {
                continue;
            }
            event.getEntity()
                    .getWorld()
                    .spawnEntity(
                            event.getEntity().getLocation(), event.getEntity().getType());
        }
    }

    private List<Block> joinedTo(Block from, int limit, boolean sameMaterial) {
        List<Block> found = new ArrayList<>();
        Set<org.bukkit.Location> seen = new HashSet<>();
        List<Block> queue = new ArrayList<>();
        queue.add(from);
        seen.add(from.getLocation());
        while (!queue.isEmpty() && found.size() < limit) {
            Block current = queue.remove(queue.size() - 1);
            for (int[] side : AROUND) {
                Block next = current.getRelative(side[0], side[1], side[2]);
                if (!seen.add(next.getLocation())) {
                    continue;
                }
                if (next.getType().isAir() || (sameMaterial && next.getType() != from.getType())) {
                    continue;
                }
                found.add(next);
                queue.add(next);
                if (found.size() >= limit) {
                    return found;
                }
            }
        }
        return found;
    }

    private void breakIt(Player player, Block block) {
        breaking.add(block.getLocation());
        try {
            block.breakNaturally(player.getInventory().getItemInMainHand(), true);
        } finally {
            breaking.remove(block.getLocation());
        }
    }

    private static double roll() {
        return ThreadLocalRandom.current().nextDouble();
    }
}
