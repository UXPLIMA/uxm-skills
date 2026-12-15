package com.uxplima.skills.application.port;

import java.util.UUID;

import com.uxplima.skills.domain.SkillId;

public interface Ledgers {

    boolean claimFirstTime(UUID player, SkillId skill, String key);

    boolean claimCapstone(UUID player, SkillId skill);

    boolean hasCapstone(UUID player, SkillId skill);

    void clear(UUID player);
}
