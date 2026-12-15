package com.uxplima.skills.application.port;

import java.util.Set;
import java.util.UUID;

import com.uxplima.skills.domain.SkillId;

public interface Choices {

    Set<SkillId> chosen(UUID player);

    boolean choose(UUID player, SkillId skill, int limit);

    void forget(UUID player, SkillId skill);

    void clear(UUID player);
}
