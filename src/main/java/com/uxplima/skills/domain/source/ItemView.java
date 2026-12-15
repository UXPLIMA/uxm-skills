package com.uxplima.skills.domain.source;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;

public record ItemView(
        String material, String displayName, List<String> lore, OptionalInt customModelData, String potionType) {

    private static final ItemView NOTHING = new ItemView("AIR", "", List.of(), OptionalInt.empty(), "");

    public ItemView {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(customModelData, "customModelData");
        Objects.requireNonNull(potionType, "potionType");
        material = material.trim().toUpperCase(Locale.ROOT);
        potionType = potionType.trim().toUpperCase(Locale.ROOT);
        lore = List.copyOf(lore);
    }

    public static ItemView nothing() {
        return NOTHING;
    }

    public static ItemView of(String material) {
        return new ItemView(material, "", List.of(), OptionalInt.empty(), "");
    }

    public ItemView withName(String name) {
        return new ItemView(material, name, lore, customModelData, potionType);
    }

    public boolean isEmpty() {
        return "AIR".equals(material);
    }
}
