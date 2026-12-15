package com.uxplima.skills.application.port;

import java.util.UUID;

@FunctionalInterface
public interface Drops {

    void give(UUID player, String material, int amount);

    static Drops nowhere() {
        return (player, material, amount) -> {};
    }
}
