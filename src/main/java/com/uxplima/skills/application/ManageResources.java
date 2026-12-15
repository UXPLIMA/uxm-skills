package com.uxplima.skills.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.uxplima.skills.application.port.ResourcePools;
import com.uxplima.skills.application.port.ResourceStore;
import com.uxplima.skills.domain.resource.Pool;
import com.uxplima.skills.domain.resource.Resource;
import com.uxplima.skills.domain.resource.ResourceCatalogue;
import com.uxplima.skills.domain.resource.ResourceId;

public final class ManageResources implements ResourcePools {

    private final Supplier<ResourceCatalogue> catalogue;

    private final ResourceStore store;

    private final TotalLevel levels;

    private final Map<UUID, Map<ResourceId, Pool>> pools = new ConcurrentHashMap<>();

    @FunctionalInterface
    public interface TotalLevel {

        int of(UUID player);
    }

    public ManageResources(Supplier<ResourceCatalogue> catalogue, ResourceStore store, TotalLevel levels) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.store = Objects.requireNonNull(store, "store");
        this.levels = Objects.requireNonNull(levels, "levels");
    }

    public void arrive(UUID player) {
        Objects.requireNonNull(player, "player");
        ResourceCatalogue declared = catalogue.get();
        if (declared.isEmpty()) {
            return;
        }
        Map<ResourceId, Double> stored = store.load(player);
        int level = levels.of(player);
        Map<ResourceId, Pool> held = new LinkedHashMap<>();
        for (Resource resource : declared.enabled()) {
            double maximum = resource.maximumFor(level);
            Double kept = stored.get(resource.id());
            double amount = kept == null ? resource.startingAmount(level) : kept;
            held.put(resource.id(), Pool.empty(resource.id()).at(amount, maximum));
        }
        pools.put(player, new ConcurrentHashMap<>(held));
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        pools.remove(player);
    }

    public void reset(UUID player) {
        Objects.requireNonNull(player, "player");
        pools.remove(player);
        store.clear(player);
        arrive(player);
    }

    public void tick(List<UUID> online) {
        Objects.requireNonNull(online, "online");
        ResourceCatalogue declared = catalogue.get();
        if (declared.isEmpty()) {
            return;
        }
        for (UUID player : online) {
            regenerate(player, declared);
        }
    }

    private void regenerate(UUID player, ResourceCatalogue declared) {
        Map<ResourceId, Pool> held = pools.get(player);
        if (held == null) {
            return;
        }
        int level = levels.of(player);
        for (Resource resource : declared.enabled()) {
            Pool pool = held.get(resource.id());
            if (pool == null) {
                continue;
            }
            double maximum = resource.maximumFor(level);
            Pool moved = pool.regenerated(resource.regenerationFor(level), maximum);
            if (moved.amount() != pool.amount()) {
                held.put(resource.id(), moved);
                store.save(player, resource.id(), moved.amount());
            }
        }
    }

    @Override
    public double amount(UUID player, ResourceId resource) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(resource, "resource");
        Pool pool = pools.getOrDefault(player, Map.of()).get(resource);
        return pool == null ? 0.0d : pool.amount();
    }

    @Override
    public double maximum(UUID player, ResourceId resource) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(resource, "resource");
        return catalogue
                .get()
                .find(resource)
                .map(declared -> declared.maximumFor(levels.of(player)))
                .orElse(0.0d);
    }

    @Override
    public boolean canPay(UUID player, ResourceId resource, double cost) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(resource, "resource");
        if (cost <= 0.0d || !isLive(resource)) {
            return true;
        }
        Pool pool = pools.getOrDefault(player, Map.of()).get(resource);
        return pool != null && pool.canPay(cost);
    }

    @Override
    public boolean spend(UUID player, ResourceId resource, double cost) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(resource, "resource");
        if (cost <= 0.0d || !isLive(resource)) {
            return true;
        }
        Map<ResourceId, Pool> held = pools.get(player);
        if (held == null) {
            return false;
        }
        Pool pool = held.get(resource);
        if (pool == null) {
            return false;
        }
        Optional<Pool> paid = pool.spending(cost);
        if (paid.isEmpty()) {
            return false;
        }
        held.put(resource, paid.get());
        store.save(player, resource, paid.get().amount());
        return true;
    }

    public double fraction(UUID player, ResourceId resource) {
        Pool pool = pools.getOrDefault(player, Map.of()).get(resource);
        return pool == null ? 0.0d : pool.fraction(maximum(player, resource));
    }

    private boolean isLive(ResourceId resource) {
        return catalogue.get().find(resource).map(Resource::enabled).orElse(false);
    }
}
