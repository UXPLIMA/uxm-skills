package com.uxplima.skills.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.projectiles.ProjectileSource;

import com.uxplima.skills.adapter.inbound.Awards;
import com.uxplima.skills.adapter.outbound.Items;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceCatalogue;
import com.uxplima.skills.domain.source.SourceType;
import com.uxplima.uxmlib.content.ContentNames;
import org.jspecify.annotations.Nullable;

public final class CombatListener implements Listener {

    private final Awards awards;
    private final SourceCatalogue.Lookup sources;

    public CombatListener(Awards awards, SourceCatalogue.Lookup sources) {
        this.awards = Objects.requireNonNull(awards, "awards");
        this.sources = Objects.requireNonNull(sources, "sources");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        Player attacker = attackerOf(event.getDamager());
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        if (!sources.current().handles(SourceType.ENTITY_DAMAGE)) {
            return;
        }
        Occurrence occurrence = Occurrence.of(SourceType.ENTITY_DAMAGE, ContentNames.of(victim))
                .withItem(Items.view(attacker.getInventory().getItemInMainHand()))
                .withAmount(event.getFinalDamage())
                .withMaximumHealth(maximumHealthOf(victim))
                .withDamageCause(event.getCause().name());
        awards.award(attacker.getUniqueId(), occurrence, Optional.empty(), Optional.of(victim.getUniqueId()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTakeDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        double damage = event.getFinalDamage();
        if (player.getHealth() - damage <= 0.0d) {
            return;
        }
        SourceType type = player.isBlocking() ? SourceType.DAMAGE_BLOCKED : SourceType.DAMAGE_TAKEN;
        if (!sources.current().handles(type)) {
            return;
        }
        Occurrence occurrence = Occurrence.of(type, event.getCause().name())
                .withItem(Items.view(player.getInventory().getItemInMainHand()))
                .withAmount(damage)
                .withDamageCause(event.getCause().name());
        awards.award(player.getUniqueId(), occurrence, Optional.empty(), Optional.empty());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer == null || !sources.current().handles(SourceType.ENTITY_KILL)) {
            return;
        }
        Occurrence occurrence = Occurrence.of(SourceType.ENTITY_KILL, ContentNames.of(dead))
                .withItem(Items.view(killer.getInventory().getItemInMainHand()))
                .withMaximumHealth(maximumHealthOf(dead));
        awards.award(killer.getUniqueId(), occurrence, Optional.empty(), Optional.of(dead.getUniqueId()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player breeder)) {
            return;
        }
        Occurrence occurrence = Occurrence.of(SourceType.BLOCK_COLLECT, ContentNames.of(event.getEntity()))
                .withItem(Items.view(breeder.getInventory().getItemInMainHand()));
        awards.award(
                breeder.getUniqueId(),
                occurrence,
                Optional.empty(),
                Optional.of(event.getEntity().getUniqueId()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        Occurrence occurrence = Occurrence.of(SourceType.BLOCK_COLLECT, ContentNames.of(event.getEntity()))
                .withItem(Items.view(event.getItem()));
        awards.award(
                event.getPlayer().getUniqueId(),
                occurrence,
                Optional.empty(),
                Optional.of(event.getEntity().getUniqueId()));
    }

    private static @Nullable Player attackerOf(org.bukkit.entity.Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            return shooter instanceof Player player ? player : null;
        }
        return null;
    }

    private static double maximumHealthOf(LivingEntity entity) {
        var attribute = entity.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        return attribute == null ? entity.getHealth() : attribute.getValue();
    }
}
