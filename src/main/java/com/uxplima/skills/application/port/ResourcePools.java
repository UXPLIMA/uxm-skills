package com.uxplima.skills.application.port;

import java.util.UUID;

import com.uxplima.skills.domain.resource.ResourceId;

public interface ResourcePools {

    double amount(UUID player, ResourceId resource);

    double maximum(UUID player, ResourceId resource);

    boolean canPay(UUID player, ResourceId resource, double cost);

    boolean spend(UUID player, ResourceId resource, double cost);

    static ResourcePools none() {
        return new ResourcePools() {

            @Override
            public double amount(UUID player, ResourceId resource) {
                return 0.0d;
            }

            @Override
            public double maximum(UUID player, ResourceId resource) {
                return 0.0d;
            }

            @Override
            public boolean canPay(UUID player, ResourceId resource, double cost) {
                return true;
            }

            @Override
            public boolean spend(UUID player, ResourceId resource, double cost) {
                return true;
            }
        };
    }
}
