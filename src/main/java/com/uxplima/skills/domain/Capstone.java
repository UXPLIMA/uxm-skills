package com.uxplima.skills.domain;

import java.util.List;
import java.util.Objects;

public record Capstone(Localised badge, List<String> actions) {

    private static final Capstone NONE = new Capstone(Localised.of(""), List.of());

    public Capstone {
        Objects.requireNonNull(badge, "badge");
        Objects.requireNonNull(actions, "actions");
        actions = List.copyOf(actions);
    }

    public static Capstone none() {
        return NONE;
    }

    public boolean isEmpty() {
        return badge.fallback().isBlank() && actions.isEmpty();
    }

    public static String claimKey(SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        return "capstone/" + skill.value();
    }
}
