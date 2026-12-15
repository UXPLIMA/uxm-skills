package com.uxplima.skills.application.port;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.domain.Ability;

@FunctionalInterface
public interface AbilityLevels {

    int levelOf(UUID player, Ability ability, int skillLevel);

    static AbilityLevels fromTheFile() {
        return (player, ability, skillLevel) ->
                Objects.requireNonNull(ability, "ability").levelAt(skillLevel);
    }
}
