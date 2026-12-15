package com.uxplima.skills.adapter.outbound.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.skills.domain.Display;
import com.uxplima.skills.domain.Localised;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

final class Nodes {

    private Nodes() {}

    static Localised localised(ConfigurationNode node, String fallbackLanguage, String fallback) {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
        if (node.virtual() || node.empty()) {
            return Localised.of(fallback);
        }
        if (!node.isMap()) {
            String written = String.valueOf(node.raw());
            return ContentLines.named(written, fallbackLanguage).orElseGet(() -> Localised.of(written));
        }
        Map<String, String> byLanguage = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> child :
                node.childrenMap().entrySet()) {
            byLanguage.put(
                    String.valueOf(child.getKey()),
                    String.valueOf(child.getValue().raw()));
        }
        if (byLanguage.isEmpty()) {
            return Localised.of(fallback);
        }
        return Localised.of(byLanguage, fallbackLanguage);
    }

    static Display display(ConfigurationNode node, String fallbackLanguage, String name, String icon, int slot) {
        Objects.requireNonNull(node, "node");
        return new Display(
                localised(node.node("name"), fallbackLanguage, name),
                localised(node.node("description"), fallbackLanguage, ""),
                node.node("icon").getString(icon),
                node.node("slot").getInt(slot),
                node.node("colour").getString(Display.DEFAULT_COLOUR));
    }

    static List<String> strings(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        if (node.virtual() || node.empty()) {
            return List.of();
        }
        try {
            List<String> read = node.getList(String.class);
            return read == null ? List.of() : List.copyOf(read);
        } catch (SerializationException notAList) {
            throw new IllegalArgumentException("the key " + path(node) + " must be a list of text", notAList);
        }
    }

    static List<String> identifiers(ConfigurationNode node) {
        List<String> read = strings(node);
        List<String> names = new ArrayList<>(read.size());
        for (String entry : read) {
            names.add(entry.trim().toLowerCase(Locale.ROOT));
        }
        return List.copyOf(names);
    }

    static String path(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        StringBuilder text = new StringBuilder();
        for (Object part : node.path()) {
            if (text.length() > 0) {
                text.append('.');
            }
            text.append(part);
        }
        return text.length() == 0 ? "(the whole file)" : text.toString();
    }
}
