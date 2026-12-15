package com.uxplima.skills.domain.source;

import java.util.Objects;
import java.util.Set;

final class ItemFilterMatching {

    private ItemFilterMatching() {}

    static boolean anyKey(Set<String> patterns, String name) {
        Objects.requireNonNull(patterns, "patterns");
        Objects.requireNonNull(name, "name");
        if (patterns.contains(name)) {
            return true;
        }
        for (String pattern : patterns) {
            if (pattern.indexOf('*') >= 0 && ItemFilter.matches(pattern, name)) {
                return true;
            }
        }
        return false;
    }
}
