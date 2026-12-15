package com.uxplima.skills.application.port;

import java.util.UUID;

import com.uxplima.skills.domain.SkillId;

@FunctionalInterface
public interface MultiplierSource {

    double forSkill(UUID player, SkillId skill);
}
