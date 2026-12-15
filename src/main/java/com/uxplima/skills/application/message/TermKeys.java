package com.uxplima.skills.application.message;

import java.util.Objects;

import com.uxplima.skills.domain.antifarm.Term;

public final class TermKeys {

    private TermKeys() {}

    public static Keys of(Term term) {
        Objects.requireNonNull(term, "term");
        return switch (term) {
            case PLACED -> Keys.ANTIFARM_PLACED;
            case REPLACED -> Keys.ANTIFARM_REPLACED;
            case BONE_MEAL -> Keys.ANTIFARM_BONE_MEAL;
            case GENERATED -> Keys.ANTIFARM_GENERATED;
            case HEAT -> Keys.ANTIFARM_HEAT;
            case PRESSURE -> Keys.ANTIFARM_PRESSURE;
            case STILLNESS -> Keys.ANTIFARM_STILLNESS;
            case ADJACENCY -> Keys.ANTIFARM_ADJACENCY;
            case FIELD_CYCLE -> Keys.ANTIFARM_FIELD_CYCLE;
            case SPAWNER -> Keys.ANTIFARM_SPAWNER;
        };
    }
}
