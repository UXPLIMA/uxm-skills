package com.uxplima.skills.application.port;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.StatId;

public interface ItemBonuses {

    double held(UUID player);

    double worn(UUID player);

    default double held(UUID player, SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        return held(player);
    }

    default double worn(UUID player, SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        return worn(player);
    }

    default double statFrom(UUID player, StatId stat) {
        Objects.requireNonNull(stat, "stat");
        return 0.0d;
    }
}
