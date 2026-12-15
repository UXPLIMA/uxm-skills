package com.uxplima.skills.domain.boost;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.skills.domain.SkillId;

public record BoostCalendar(List<ScheduledBoost> boosts) {

    private static final BoostCalendar EMPTY = new BoostCalendar(List.of());

    public BoostCalendar {
        Objects.requireNonNull(boosts, "boosts");
        boosts = List.copyOf(boosts);
    }

    public static BoostCalendar empty() {
        return EMPTY;
    }

    public double multiplierFor(SkillId skill, ZonedDateTime when) {
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(when, "when");
        double total = 1.0d;
        for (ScheduledBoost boost : boosts) {
            if (boost.covers(skill) && boost.isLiveAt(when)) {
                total *= boost.multiplier();
            }
        }
        return total;
    }

    public List<ScheduledBoost> liveAt(ZonedDateTime when) {
        Objects.requireNonNull(when, "when");
        List<ScheduledBoost> live = new ArrayList<>();
        for (ScheduledBoost boost : boosts) {
            if (boost.isLiveAt(when)) {
                live.add(boost);
            }
        }
        return List.copyOf(live);
    }

    public boolean isEmpty() {
        return boosts.isEmpty();
    }
}
