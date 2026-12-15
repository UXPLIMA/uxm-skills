package com.uxplima.skills.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record StatId(String value) implements Comparable<StatId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,30}[a-z0-9])?");

    public StatId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "a stat id is 1 to 32 lower-case letters, digits and hyphens, got: " + value);
        }
    }

    public static StatId of(String text) {
        Objects.requireNonNull(text, "text");
        return new StatId(text.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public int compareTo(StatId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
