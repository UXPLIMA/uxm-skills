package com.uxplima.skills.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Gates(Map<String, Integer> items, Map<String, List<String>> blocks) {

    private static final Gates NONE = new Gates(Map.of(), Map.of());

    public Gates {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(blocks, "blocks");
        items = upperKeys(items);
        Map<String, List<String>> conditions = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : blocks.entrySet()) {
            conditions.put(entry.getKey().trim().toUpperCase(Locale.ROOT), List.copyOf(entry.getValue()));
        }
        blocks = Map.copyOf(conditions);
    }

    public static Gates none() {
        return NONE;
    }

    public boolean isEmpty() {
        return items.isEmpty() && blocks.isEmpty();
    }

    public Optional<Integer> levelFor(String material) {
        Objects.requireNonNull(material, "material");
        return Optional.ofNullable(items.get(material.toUpperCase(Locale.ROOT)));
    }

    public List<String> conditionsFor(String material) {
        Objects.requireNonNull(material, "material");
        return blocks.getOrDefault(material.toUpperCase(Locale.ROOT), List.of());
    }

    private static Map<String, Integer> upperKeys(Map<String, Integer> values) {
        Map<String, Integer> found = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            found.put(entry.getKey().trim().toUpperCase(Locale.ROOT), entry.getValue());
        }
        return Map.copyOf(found);
    }
}
