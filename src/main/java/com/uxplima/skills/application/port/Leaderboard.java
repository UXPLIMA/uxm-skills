package com.uxplima.skills.application.port;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.skills.domain.SkillId;

public interface Leaderboard {

    record Standing(int position, UUID player, String name, long experience, int level) {

        public Standing {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(name, "name");
            if (position < 1) {
                throw new IllegalArgumentException("a position starts at 1, got: " + position);
            }
            if (experience < 0L) {
                throw new IllegalArgumentException("experience must not be negative, got: " + experience);
            }
        }
    }

    enum Board {
        SKILL,

        TOTAL,

        AVERAGE
    }

    List<Standing> top(Board board, Optional<SkillId> skill, int limit);

    OptionalInt positionOf(UUID player, Board board, Optional<SkillId> skill);

    void refresh();
}
