package com.uxplima.skills.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.skills.application.AwardForOccurrence;

@FunctionalInterface
public interface Publication {

    void announce(UUID player, List<AwardForOccurrence.Award> awards);

    static Publication silent() {
        return (player, awards) -> {};
    }
}
