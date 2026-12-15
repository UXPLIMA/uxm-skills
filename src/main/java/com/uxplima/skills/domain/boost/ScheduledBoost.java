package com.uxplima.skills.domain.boost;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.uxplima.skills.domain.SkillId;

public record ScheduledBoost(
        String id, Set<DayOfWeek> days, LocalTime from, LocalTime to, double multiplier, Set<SkillId> skills) {

    public ScheduledBoost {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(days, "days");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(skills, "skills");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a scheduled boost needs a name");
        }
        if (!Double.isFinite(multiplier) || multiplier < 0.0d) {
            throw new IllegalArgumentException("the multiplier of " + id + " must be a finite number at or above zero");
        }
        days = Set.copyOf(days);
        skills = Set.copyOf(skills);
    }

    public boolean isLiveAt(ZonedDateTime when) {
        Objects.requireNonNull(when, "when");
        return runsOn(when.getDayOfWeek(), when.toLocalTime());
    }

    public boolean covers(SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        return skills.isEmpty() || skills.contains(skill);
    }

    public static DayOfWeek dayNamed(String text) {
        return DayOfWeek.valueOf(text.trim().toUpperCase(Locale.ROOT));
    }

    private boolean runsOn(DayOfWeek day, LocalTime time) {
        if (crossesMidnight()) {
            boolean tonight = onDay(day) && !time.isBefore(from);
            boolean fromYesterday = onDay(day.minus(1)) && !time.isAfter(to);
            return tonight || fromYesterday;
        }
        return onDay(day) && !time.isBefore(from) && !time.isAfter(to);
    }

    private boolean crossesMidnight() {
        return to.isBefore(from);
    }

    private boolean onDay(DayOfWeek day) {
        return days.isEmpty() || days.contains(day);
    }
}
