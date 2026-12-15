package com.uxplima.skills.api;

import java.util.Objects;
import java.util.Set;

public record PublishedSource(String id, String skill, String type, Set<String> keys, double experience, double money) {

    public PublishedSource {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(type, "type");
        keys = Set.copyOf(Objects.requireNonNull(keys, "keys"));
    }
}
