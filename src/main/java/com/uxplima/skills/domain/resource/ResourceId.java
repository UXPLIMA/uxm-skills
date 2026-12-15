package com.uxplima.skills.domain.resource;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record ResourceId(String value) implements Comparable<ResourceId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,30}[a-z0-9])?");

    public ResourceId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "a resource id is 1 to 32 lower-case letters, digits and hyphens, got: " + value);
        }
    }

    public static ResourceId of(String text) {
        Objects.requireNonNull(text, "text");
        return new ResourceId(text.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public int compareTo(ResourceId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
