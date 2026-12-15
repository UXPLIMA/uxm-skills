package com.uxplima.skills.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Skill(
        SkillId id,
        Display display,
        boolean enabled,
        LevelCurve curve,
        Map<StatId, LevelSeries> statPoints,
        List<AbilityId> abilities,
        String sourceFile,
        List<String> earnConditions,
        Capstone capstone,
        Gates gates,
        Loot loot) {

    public Skill {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(curve, "curve");
        Objects.requireNonNull(statPoints, "statPoints");
        Objects.requireNonNull(abilities, "abilities");
        Objects.requireNonNull(sourceFile, "sourceFile");
        Objects.requireNonNull(earnConditions, "earnConditions");
        Objects.requireNonNull(capstone, "capstone");
        Objects.requireNonNull(gates, "gates");
        Objects.requireNonNull(loot, "loot");
        statPoints = Map.copyOf(statPoints);
        abilities = List.copyOf(abilities);
        earnConditions = List.copyOf(earnConditions);
    }

    public String earnPermission() {
        return "uxmskills.skill." + id.value();
    }

    public int levelFor(long experience) {
        return curve.levelFor(experience);
    }

    public boolean isFinished(long experience) {
        return experience >= curve.maximumTotal();
    }

    public Map<StatId, Integer> statPointsAt(int level) {
        if (level < 0) {
            throw new IllegalArgumentException("a level must not be negative, got: " + level);
        }
        int reached = Math.min(level, curve.maximumLevel());
        Map<StatId, Integer> totals = new LinkedHashMap<>();
        for (Map.Entry<StatId, LevelSeries> entry : statPoints.entrySet()) {
            int sum = 0;
            for (int at = LevelCurve.FIRST_LEVEL; at <= reached; at++) {
                sum += (int) Numbers.asAmount(entry.getValue().valueAt(at));
            }
            totals.put(entry.getKey(), sum);
        }
        return Map.copyOf(totals);
    }

    public int statPointsGrantedAt(StatId stat, int level) {
        Objects.requireNonNull(stat, "stat");
        LevelSeries series = statPoints.get(stat);
        if (series == null) {
            return 0;
        }
        return (int) Numbers.asAmount(series.valueAt(level));
    }
}
