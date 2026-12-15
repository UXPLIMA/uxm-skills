package com.uxplima.skills.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.skills.domain.resource.ResourceId;

public interface ResourceStore {

    Map<ResourceId, Double> load(UUID player);

    void save(UUID player, ResourceId resource, double amount);

    void clear(UUID player);

    static ResourceStore none() {
        return new ResourceStore() {

            @Override
            public Map<ResourceId, Double> load(UUID player) {
                return Map.of();
            }

            @Override
            public void save(UUID player, ResourceId resource, double amount) {}

            @Override
            public void clear(UUID player) {}
        };
    }
}
