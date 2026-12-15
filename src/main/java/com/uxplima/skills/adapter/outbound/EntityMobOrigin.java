package com.uxplima.skills.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.skills.application.port.MobOrigin;

public final class EntityMobOrigin implements MobOrigin, Listener {

    private static final byte MARKED = 1;

    private final Server server;
    private final NamespacedKey key;

    public EntityMobOrigin(Server server, NamespacedKey key) {
        this.server = Objects.requireNonNull(server, "server");
        this.key = Objects.requireNonNull(key, "key");
    }

    @Override
    public boolean isFromSpawner(UUID entity) {
        Objects.requireNonNull(entity, "entity");
        Entity found = server.getEntity(entity);
        return found != null && isMarked(found);
    }

    @Override
    public void markFromSpawner(UUID entity) {
        Objects.requireNonNull(entity, "entity");
        Entity found = server.getEntity(entity);
        if (found != null) {
            mark(found);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.SPAWNER) {
            mark(event.getEntity());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (!isMarked(event.getEntity())) {
            return;
        }
        for (Entity born : event.getTransformedEntities()) {
            mark(born);
        }
    }

    private boolean isMarked(Entity entity) {
        Byte held = entity.getPersistentDataContainer().get(key, PersistentDataType.BYTE);
        return held != null && held == MARKED;
    }

    private void mark(Entity entity) {
        if (!(entity instanceof LivingEntity)) {
            return;
        }
        entity.getPersistentDataContainer().set(key, PersistentDataType.BYTE, MARKED);
    }
}
