package com.uxplima.skills.application.port;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;

public interface ProgressRepository {

    record Applied(SkillProgress before, SkillProgress after) {

        public Applied {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
        }

        public boolean changed() {
            return before.experience() != after.experience();
        }
    }

    SkillProgress find(UUID owner, SkillId skill);

    Optional<SkillProgress> peek(UUID owner, SkillId skill);

    Map<SkillId, SkillProgress> findAll(UUID owner);

    Applied apply(UUID owner, SkillId skill, UnaryOperator<SkillProgress> change);

    void clear(UUID owner);

    void rememberName(UUID owner, String name);

    boolean isActiveFor(UUID owner);
}
