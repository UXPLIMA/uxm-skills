package com.uxplima.skills.domain.source;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record BlockStates(Map<String, String> values) {

    private static final BlockStates NONE = new BlockStates(Map.of());

    public BlockStates {
        Objects.requireNonNull(values, "values");
        Map<String, String> normalised = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            normalised.put(
                    entry.getKey().trim().toLowerCase(Locale.ROOT),
                    entry.getValue().trim().toLowerCase(Locale.ROOT));
        }
        values = Map.copyOf(normalised);
    }

    public static BlockStates none() {
        return NONE;
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public boolean matches(BlockStates actual) {
        Objects.requireNonNull(actual, "actual");
        for (Map.Entry<String, String> wanted : values.entrySet()) {
            String held = actual.values.get(wanted.getKey());
            if (held == null || !held.equals(wanted.getValue())) {
                return false;
            }
        }
        return true;
    }

    public Map<String, Double> numbers() {
        Map<String, Double> found = new HashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            asNumber(entry.getValue()).ifPresent(number -> found.put(entry.getKey(), number));
        }
        return found;
    }

    private static java.util.Optional<Double> asNumber(String value) {
        try {
            return java.util.Optional.of(Double.parseDouble(value));
        } catch (NumberFormatException notANumber) {
            return java.util.Optional.empty();
        }
    }
}
