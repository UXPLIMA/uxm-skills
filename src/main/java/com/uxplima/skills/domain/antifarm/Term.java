package com.uxplima.skills.domain.antifarm;

import java.util.Locale;

public enum Term {
    PLACED,

    REPLACED,

    BONE_MEAL,

    GENERATED,

    HEAT,

    PRESSURE,

    STILLNESS,

    ADJACENCY,

    FIELD_CYCLE,

    SPAWNER;

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public boolean isPenalty() {
        return this != ADJACENCY && this != FIELD_CYCLE;
    }
}
