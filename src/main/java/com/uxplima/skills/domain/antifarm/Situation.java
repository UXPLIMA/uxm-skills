package com.uxplima.skills.domain.antifarm;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.SkillId;

public record Situation(
        SkillId skill,
        String activity,
        Optional<BlockRef> block,
        boolean placedByPlayer,
        boolean generated,
        boolean fromSpawner,
        int placedNeighbours,
        boolean cropHarvest,
        boolean still) {

    public Situation {
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(block, "block");
        if (placedNeighbours < 0) {
            throw new IllegalArgumentException("a count of neighbours must not be negative");
        }
    }

    public static Situation of(SkillId skill, String activity) {
        return new Situation(skill, activity, Optional.empty(), false, false, false, 0, false, false);
    }

    public Situation at(BlockRef where) {
        return new Situation(
                skill,
                activity,
                Optional.of(where),
                placedByPlayer,
                generated,
                fromSpawner,
                placedNeighbours,
                cropHarvest,
                still);
    }

    public Situation withLedger(boolean placed, int neighbours) {
        return new Situation(skill, activity, block, placed, generated, fromSpawner, neighbours, cropHarvest, still);
    }

    public Situation asGenerated(boolean wasGenerated) {
        return new Situation(
                skill,
                activity,
                block,
                placedByPlayer,
                wasGenerated,
                fromSpawner,
                placedNeighbours,
                cropHarvest,
                still);
    }

    public Situation fromASpawner(boolean spawned) {
        return new Situation(
                skill, activity, block, placedByPlayer, generated, spawned, placedNeighbours, cropHarvest, still);
    }

    public Situation asCropHarvest(boolean harvest) {
        return new Situation(
                skill, activity, block, placedByPlayer, generated, fromSpawner, placedNeighbours, harvest, still);
    }

    public Situation whileStill(boolean notMoving) {
        return new Situation(
                skill,
                activity,
                block,
                placedByPlayer,
                generated,
                fromSpawner,
                placedNeighbours,
                cropHarvest,
                notMoving);
    }

    public String pressureKey() {
        return skill.value() + "/" + activity;
    }
}
