package com.uxplima.skills.application.port;

import java.util.UUID;

import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.antifarm.RateBreakdown;

public interface Notifications {

    void pool(UUID player, Skill skill, long amount, long total, RateBreakdown rate);

    void flush(UUID player);
}
