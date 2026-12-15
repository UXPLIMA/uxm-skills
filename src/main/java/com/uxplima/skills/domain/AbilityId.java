package com.uxplima.skills.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record AbilityId(String value) implements Comparable<AbilityId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,46}[a-z0-9])?");

    public AbilityId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "an ability id is 1 to 48 lower-case letters, digits and hyphens, got: " + value);
        }
    }

    public static AbilityId of(String text) {
        Objects.requireNonNull(text, "text");
        return new AbilityId(text.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public int compareTo(AbilityId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
