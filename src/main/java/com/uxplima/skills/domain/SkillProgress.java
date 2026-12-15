package com.uxplima.skills.domain;

import java.util.Objects;
import java.util.UUID;

public record SkillProgress(UUID owner, SkillId skill, long experience) {

    public SkillProgress {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(skill, "skill");
        if (experience < 0L) {
            throw new IllegalArgumentException("experience must not be negative, got: " + experience);
        }
    }

    public static SkillProgress empty(UUID owner, SkillId skill) {
        return new SkillProgress(owner, skill, 0L);
    }

    public int levelOn(LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        return curve.levelFor(experience);
    }

    public boolean isAtMaximum(LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        return experience >= curve.maximumTotal();
    }

    public SkillProgress plus(long amount, LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        if (amount < 0L) {
            throw new IllegalArgumentException("an added amount must not be negative, got: " + amount);
        }
        long ceiling = curve.maximumTotal();
        long raised = experience > ceiling - amount ? ceiling : experience + amount;
        return new SkillProgress(owner, skill, Math.min(raised, ceiling));
    }

    public SkillProgress minus(long amount) {
        if (amount < 0L) {
            throw new IllegalArgumentException("a removed amount must not be negative, got: " + amount);
        }
        return new SkillProgress(owner, skill, Math.max(0L, experience - amount));
    }

    public SkillProgress atLevel(int level, LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        return new SkillProgress(owner, skill, curve.totalFor(level));
    }

    public SkillProgress keepingRatioOfLevel(double ratio, LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        if (!Double.isFinite(ratio) || ratio < 0.0d || ratio > 1.0d) {
            throw new IllegalArgumentException("a keep ratio is between 0.0 and 1.0, got: " + ratio);
        }
        long into = curve.progressInto(experience);
        long kept = (long) Math.floor(into * ratio);
        return new SkillProgress(owner, skill, experience - into + kept);
    }

    public SkillProgress cleared() {
        return new SkillProgress(owner, skill, 0L);
    }
}
