package com.uxplima.skills.domain.points;

public record PointRules(boolean enabled, double perSkillLevel, int startingPoints, boolean refundable) {

    private static final PointRules OFF = new PointRules(false, 1, 0, true);

    public PointRules {
        if (!Double.isFinite(perSkillLevel) || perSkillLevel < 0) {
            throw new IllegalArgumentException(
                    "points.per-skill-level is a finite number at or above zero, got: " + perSkillLevel);
        }
        if (startingPoints < 0) {
            throw new IllegalArgumentException("points.starting is not negative, got: " + startingPoints);
        }
    }

    public static PointRules off() {
        return OFF;
    }

    public int earnedAt(int skillLevel) {
        if (!enabled) {
            return 0;
        }
        int levelled = Math.max(0, skillLevel - 1);
        return startingPoints + (int) Math.floor(levelled * perSkillLevel);
    }
}
