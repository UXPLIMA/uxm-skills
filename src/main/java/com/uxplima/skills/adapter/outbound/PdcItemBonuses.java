package com.uxplima.skills.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.skills.application.port.ItemBonuses;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.StatId;
import org.jspecify.annotations.Nullable;

public final class PdcItemBonuses implements ItemBonuses {

    private static final String SKILLS = "skills";

    private static final String STATS = "stats";

    private final Server server;
    private final NamespacedKey key;

    public PdcItemBonuses(Server server, NamespacedKey key) {
        this.server = Objects.requireNonNull(server, "server");
        this.key = Objects.requireNonNull(key, "key");
    }

    @Override
    public double held(UUID player) {
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        return online == null ? 1.0d : factorOf(online.getInventory().getItemInMainHand());
    }

    @Override
    public double worn(UUID player) {
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        if (online == null) {
            return 1.0d;
        }
        double total = 1.0d;
        for (@Nullable ItemStack piece : online.getInventory().getArmorContents()) {
            total *= factorOf(piece);
        }
        return total;
    }

    @Override
    public double held(UUID player, SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        return online == null ? 1.0d : factorOf(online.getInventory().getItemInMainHand(), skill);
    }

    @Override
    public double worn(UUID player, SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        if (online == null) {
            return 1.0d;
        }
        double total = 1.0d;
        for (@Nullable ItemStack piece : online.getInventory().getArmorContents()) {
            total *= factorOf(piece, skill);
        }
        return total;
    }

    @Override
    public double statFrom(UUID player, StatId stat) {
        Objects.requireNonNull(stat, "stat");
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        if (online == null) {
            return 0.0d;
        }
        double total = amountOf(online.getInventory().getItemInMainHand(), stat);
        for (@Nullable ItemStack piece : online.getInventory().getArmorContents()) {
            total += amountOf(piece, stat);
        }
        return total;
    }

    public ItemStack markSkill(ItemStack stack, SkillId skill, double factor) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(skill, "skill");
        if (!Double.isFinite(factor) || factor < 0.0d) {
            throw new IllegalArgumentException("an item multiplier must be finite and at or above zero");
        }
        return write(stack, SKILLS, skill.value(), factor, 1.0d);
    }

    public ItemStack markStat(ItemStack stack, StatId stat, double amount) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(stat, "stat");
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("an item stat modifier must be a finite number");
        }
        return write(stack, STATS, stat.value(), amount, 0.0d);
    }

    private ItemStack write(ItemStack stack, String block, String id, double value, double neutral) {
        ItemStack marked = stack.clone();
        marked.editMeta(meta -> {
            PersistentDataContainer root = meta.getPersistentDataContainer();
            PersistentDataContainer written = root.get(blockKey(block), PersistentDataType.TAG_CONTAINER);
            if (written == null) {
                written = root.getAdapterContext().newPersistentDataContainer();
            }
            NamespacedKey entry = new NamespacedKey(key.namespace(), id);
            if (value == neutral) {
                written.remove(entry);
            } else {
                written.set(entry, PersistentDataType.DOUBLE, value);
            }
            if (written.isEmpty()) {
                root.remove(blockKey(block));
            } else {
                root.set(blockKey(block), PersistentDataType.TAG_CONTAINER, written);
            }
        });
        return marked;
    }

    private double factorOf(@Nullable ItemStack stack, SkillId skill) {
        return factorOf(stack) * entryOf(stack, SKILLS, skill.value(), 1.0d);
    }

    private double amountOf(@Nullable ItemStack stack, StatId stat) {
        return entryOf(stack, STATS, stat.value(), 0.0d);
    }

    private double entryOf(@Nullable ItemStack stack, String block, String id, double fallback) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return fallback;
        }
        PersistentDataContainer written =
                stack.getItemMeta().getPersistentDataContainer().get(blockKey(block), PersistentDataType.TAG_CONTAINER);
        if (written == null) {
            return fallback;
        }
        Double value = written.get(new NamespacedKey(key.namespace(), id), PersistentDataType.DOUBLE);
        return value == null || !Double.isFinite(value) ? fallback : value;
    }

    private NamespacedKey blockKey(String block) {
        return new NamespacedKey(key.namespace(), key.value() + "-" + block);
    }

    public ItemStack mark(ItemStack stack, double factor) {
        Objects.requireNonNull(stack, "stack");
        if (!Double.isFinite(factor) || factor < 0.0d) {
            throw new IllegalArgumentException("an item multiplier must be finite and at or above zero");
        }
        ItemStack marked = stack.clone();
        marked.editMeta(meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.DOUBLE, factor));
        return marked;
    }

    private double factorOf(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return 1.0d;
        }
        Double factor = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.DOUBLE);
        return factor == null || !Double.isFinite(factor) || factor < 0.0d ? 1.0d : factor;
    }
}
