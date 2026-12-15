package com.uxplima.skills.adapter.outbound.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.LevelSeries;
import com.uxplima.skills.domain.Stat;
import com.uxplima.skills.domain.StatId;
import com.uxplima.skills.domain.Trait;
import com.uxplima.skills.domain.expression.Expression;
import org.spongepowered.configurate.ConfigurationNode;

final class StatFileReader {

    private final String fallbackLanguage;

    StatFileReader(String fallbackLanguage) {
        this.fallbackLanguage = Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
    }

    Stat read(StatId id, ConfigurationNode root) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(root, "root");
        return new Stat(
                id,
                Nodes.display(root.node("display"), fallbackLanguage, id.value(), "PAPER", 0),
                root.node("enabled").getBoolean(true),
                SeriesReader.read(root.node("value"), LevelSeries.of("level")),
                traits(root.node("traits"), id));
    }

    private static List<Stat.TraitLink> traits(ConfigurationNode node, StatId stat) {
        List<Stat.TraitLink> links = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> child :
                node.childrenMap().entrySet()) {
            String name = String.valueOf(child.getKey());
            links.add(link(traitOf(name, stat), child.getValue()));
        }
        return List.copyOf(links);
    }

    private static Trait traitOf(String name, StatId stat) {
        return Trait.named(name)
                .orElseThrow(() -> new IllegalArgumentException(
                        "the stat " + stat + " drives a trait named " + name + ", and the traits are " + listed()));
    }

    private static Stat.TraitLink link(Trait trait, ConfigurationNode node) {
        if (!node.isMap()) {
            return new Stat.TraitLink(trait, node.getDouble(0.0d), true, Optional.empty());
        }
        return new Stat.TraitLink(
                trait,
                node.node("weight").getDouble(0.0d),
                node.node("enabled").getBoolean(true),
                formula(node.node("formula")));
    }

    private static Optional<Expression> formula(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Optional.empty();
        }
        return Optional.of(Expression.parse(String.valueOf(node.raw()).trim()));
    }

    private static String listed() {
        StringBuilder text = new StringBuilder();
        for (Trait trait : Trait.values()) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(trait.key());
        }
        return text.toString();
    }
}
