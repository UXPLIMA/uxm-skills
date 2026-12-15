package com.uxplima.skills.application;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.board.Board;

public final class ExperienceBoards {

    @FunctionalInterface
    public interface Counter {
        void add(UUID player, Board board, long amount);
    }

    private final SkillBoards boards;
    private final Counter counter;
    private final Consumer<UUID> eraser;

    public ExperienceBoards(SkillBoards boards, Counter counter, Consumer<UUID> eraser) {
        this.boards = Objects.requireNonNull(boards, "boards");
        this.counter = Objects.requireNonNull(counter, "counter");
        this.eraser = Objects.requireNonNull(eraser, "eraser");
    }

    public void earned(UUID player, SkillId skill, long experience, int levels) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        if (experience > 0) {
            counter.add(player, boards.skill(skill), experience);
        }
        if (levels > 0) {
            counter.add(player, boards.total(), levels);
            counter.add(player, boards.average(), levels);
        }
    }

    public void erase(UUID player) {
        eraser.accept(Objects.requireNonNull(player, "player"));
    }
}
