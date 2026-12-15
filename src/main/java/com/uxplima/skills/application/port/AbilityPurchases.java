package com.uxplima.skills.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.SkillId;

public interface AbilityPurchases {

    Map<AbilityId, Integer> of(UUID player, SkillId skill);

    int levelOf(UUID player, AbilityId ability);

    void set(UUID player, SkillId skill, AbilityId ability, int level);

    void refund(UUID player, SkillId skill);

    void clear(UUID player);
}
