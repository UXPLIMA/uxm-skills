package com.uxplima.skills.application.port;

import java.util.UUID;

import com.uxplima.skills.domain.Ability;

@FunctionalInterface
public interface AbilityCosts {

    boolean charge(UUID player, Ability.Cost cost);

    static AbilityCosts free() {
        return (player, cost) -> true;
    }
}
