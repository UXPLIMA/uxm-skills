package com.uxplima.skills.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record SkillId(String value) implements Comparable<SkillId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,30}[a-z0-9])?");

    public SkillId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "a skill id is 1 to 32 lower-case letters, digits and hyphens, and does not start or end "
                            + "with a hyphen, got: " + value);
        }
    }

    public static SkillId of(String text) {
        Objects.requireNonNull(text, "text");
        return new SkillId(text.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public int compareTo(SkillId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
