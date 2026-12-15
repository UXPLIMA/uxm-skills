package com.uxplima.skills.domain.source;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;

public record ItemFilter(
        Set<String> materials,
        Set<String> excluded,
        String displayName,
        String lore,
        OptionalInt customModelData,
        String potionType) {

    private static final ItemFilter ANY = new ItemFilter(Set.of(), Set.of(), "", "", OptionalInt.empty(), "");

    public ItemFilter {
        Objects.requireNonNull(materials, "materials");
        Objects.requireNonNull(excluded, "excluded");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(customModelData, "customModelData");
        Objects.requireNonNull(potionType, "potionType");
        materials = upper(materials);
        excluded = upper(excluded);
        potionType = potionType.trim().toUpperCase(Locale.ROOT);
    }

    public static ItemFilter any() {
        return ANY;
    }

    public static ItemFilter ofMaterials(Set<String> materials) {
        return new ItemFilter(materials, Set.of(), "", "", OptionalInt.empty(), "");
    }

    public boolean isAny() {
        return materials.isEmpty()
                && excluded.isEmpty()
                && displayName.isEmpty()
                && lore.isEmpty()
                && customModelData.isEmpty()
                && potionType.isEmpty();
    }

    public boolean matches(ItemView item) {
        Objects.requireNonNull(item, "item");
        if (!materials.isEmpty() && !matchesAny(materials, item.material())) {
            return false;
        }
        if (matchesAny(excluded, item.material())) {
            return false;
        }
        if (!displayName.isEmpty() && !contains(item.displayName(), displayName)) {
            return false;
        }
        if (!lore.isEmpty() && !anyLine(item.lore(), lore)) {
            return false;
        }
        if (customModelData.isPresent()
                && (item.customModelData().isEmpty()
                        || item.customModelData().getAsInt() != customModelData.getAsInt())) {
            return false;
        }
        return potionType.isEmpty() || potionType.equals(item.potionType());
    }

    private static boolean anyLine(List<String> lines, String wanted) {
        for (String line : lines) {
            if (contains(line, wanted)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String text, String wanted) {
        return text.toLowerCase(Locale.ROOT).contains(wanted.toLowerCase(Locale.ROOT));
    }

    private static boolean matchesAny(Set<String> patterns, String material) {
        for (String pattern : patterns) {
            if (matches(pattern, material)) {
                return true;
            }
        }
        return false;
    }

    static boolean matches(String pattern, String material) {
        int star = pattern.indexOf('*');
        if (star < 0) {
            return pattern.equals(material);
        }
        String head = pattern.substring(0, star);
        String tail = pattern.substring(star + 1);
        if (tail.indexOf('*') >= 0) {
            return matchesMany(pattern, material);
        }
        return material.length() >= head.length() + tail.length()
                && material.startsWith(head)
                && material.endsWith(tail);
    }

    private static boolean matchesMany(String pattern, String material) {
        String[] parts = pattern.split("\\*", -1);
        if (!material.startsWith(parts[0])) {
            return false;
        }
        int at = parts[0].length();
        for (int index = 1; index < parts.length - 1; index++) {
            if (parts[index].isEmpty()) {
                continue;
            }
            int found = material.indexOf(parts[index], at);
            if (found < 0) {
                return false;
            }
            at = found + parts[index].length();
        }
        String tail = parts[parts.length - 1];
        return material.length() - tail.length() >= at && material.endsWith(tail);
    }

    private static Set<String> upper(Set<String> names) {
        Set<String> found = new LinkedHashSet<>(names.size());
        for (String name : names) {
            found.add(name.trim().toUpperCase(Locale.ROOT));
        }
        return Set.copyOf(found);
    }
}
