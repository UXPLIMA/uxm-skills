package com.uxplima.skills.adapter.inbound.listener;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.uxplima.skills.application.AbilityUse;
import com.uxplima.skills.domain.AbilityKind;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class CombatAbilities implements Listener {

    private static final Duration BLEED_TICK = Duration.ofMillis(500L);

    private static final int TICKS_A_SECOND = 20;

    private final AbilityUse abilities;
    private final Scheduler scheduler;

    public CombatAbilities(AbilityUse abilities, Scheduler scheduler) {
        this.abilities = Objects.requireNonNull(abilities, "abilities");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        Player attacker = attackerOf(event);
        if (attacker == null) {
            return;
        }
        boolean atRange = event.getDamager() instanceof Projectile;
        AbilityKind kind = atRange ? AbilityKind.PIERCE : AbilityKind.CRITICAL_STRIKE;
        for (AbilityUse.Active active : abilities.activeAnywhere(attacker.getUniqueId(), kind)) {
            if (!abilities.rolls(active, roll()) || !abilities.take(attacker.getUniqueId(), active)) {
                continue;
            }
            event.setDamage(event.getDamage() * Math.max(1.0d, active.value()));
        }
        if (!atRange) {
            bleed(attacker, victim);
        } else {
            daze(attacker, victim);
        }
    }

    private void bleed(Player attacker, LivingEntity victim) {
        for (AbilityUse.Active active : abilities.activeAnywhere(attacker.getUniqueId(), AbilityKind.BLEED)) {
            if (!abilities.rolls(active, roll()) || !abilities.take(attacker.getUniqueId(), active)) {
                continue;
            }
            long ticks = Math.max(1L, active.ability().duration().toMillis() / BLEED_TICK.toMillis());
            wound(victim, active.value(), ticks);
        }
    }

    private void wound(LivingEntity victim, double each, long ticks) {
        long[] left = {ticks};
        scheduler.entityTimer(victim, BLEED_TICK, BLEED_TICK, handle -> {
            if (victim.isDead() || !victim.isValid() || left[0] <= 0L) {
                handle.cancel();
                return;
            }
            left[0]--;
            victim.damage(each);
            if (left[0] <= 0L) {
                handle.cancel();
            }
        });
    }

    private void daze(Player attacker, LivingEntity victim) {
        for (AbilityUse.Active active : abilities.activeAnywhere(attacker.getUniqueId(), AbilityKind.DAZE)) {
            if (!abilities.rolls(active, roll()) || roll() >= active.value()) {
                continue;
            }
            if (!abilities.take(attacker.getUniqueId(), active)) {
                continue;
            }
            int ticks = (int) (active.ability().duration().toMillis() * TICKS_A_SECOND / 1000L);
            victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, Math.max(1, ticks), 3));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }
        for (AbilityUse.Active active : abilities.activeAnywhere(killer.getUniqueId(), AbilityKind.LIFE_STEAL)) {
            if (!abilities.rolls(active, roll()) || !abilities.take(killer.getUniqueId(), active)) {
                continue;
            }
            heal(killer, active.value());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTakeDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        reduce(event, player, player.isBlocking() ? AbilityKind.SHIELD_WALL : AbilityKind.THICK_SKIN);
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            reduce(event, player, AbilityKind.SOFT_LANDING);
        }
        secondWind(player, event.getFinalDamage());
    }

    private void reduce(EntityDamageEvent event, Player player, AbilityKind kind) {
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), kind)) {
            if (!abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            double share = Math.max(0.0d, Math.min(0.9d, active.value()));
            event.setDamage(event.getDamage() * (1.0d - share));
        }
    }

    private void secondWind(Player player, double incoming) {
        double after = player.getHealth() - incoming;
        for (AbilityUse.Active active : abilities.activeAnywhere(player.getUniqueId(), AbilityKind.SECOND_WIND)) {
            if (after > active.ability().threshold() || !abilities.take(player.getUniqueId(), active)) {
                continue;
            }
            int ticks = (int) (active.ability().duration().toMillis() * TICKS_A_SECOND / 1000L);
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.REGENERATION, Math.max(1, ticks), (int) Math.max(0.0d, active.value()) - 1));
        }
    }

    private static void heal(Player player, double amount) {
        var attribute = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        double ceiling = attribute == null ? 20.0d : attribute.getValue();
        player.setHealth(Math.min(ceiling, player.getHealth() + Math.max(0.0d, amount)));
    }

    private static @org.jspecify.annotations.Nullable Player attackerOf(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            return player;
        }
        if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    private static double roll() {
        return ThreadLocalRandom.current().nextDouble();
    }

    public static List<AbilityKind> kinds() {
        return List.of(
                AbilityKind.CRITICAL_STRIKE,
                AbilityKind.PIERCE,
                AbilityKind.BLEED,
                AbilityKind.DAZE,
                AbilityKind.LIFE_STEAL,
                AbilityKind.THICK_SKIN,
                AbilityKind.SHIELD_WALL,
                AbilityKind.SOFT_LANDING,
                AbilityKind.SECOND_WIND);
    }
}
