package com.uxplima.skills.adapter.outbound.content;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.resource.Resource;
import com.uxplima.skills.domain.resource.ResourceId;
import org.spongepowered.configurate.ConfigurationNode;

final class ResourceFileReader {

    private final String fallbackLanguage;

    ResourceFileReader(String fallbackLanguage) {
        this.fallbackLanguage = Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
    }

    Resource read(ResourceId id, ConfigurationNode root) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(root, "root");
        return new Resource(
                id,
                Nodes.display(root.node("display"), fallbackLanguage, id.value(), "GLASS_BOTTLE", 0),
                root.node("enabled").getBoolean(false),
                expression(root, "maximum", "100"),
                expression(root, "regeneration", "1"),
                Duration.ofMillis(Math.max(
                        Resource.SHORTEST_PERIOD.toMillis(),
                        root.node("period-ms").getLong(Resource.SHORTEST_PERIOD.toMillis() * 5))),
                root.node("starts-full").getBoolean(true));
    }

    private static Expression expression(ConfigurationNode root, String key, String fallback) {
        ConfigurationNode node = root.node(key);
        String written = node.virtual() || node.empty()
                ? fallback
                : String.valueOf(node.raw()).trim();
        try {
            return Expression.parse(written);
        } catch (RuntimeException unreadable) {
            throw new IllegalArgumentException(
                    "the key " + key + " holds " + written + ", which is not an expression: " + unreadable.getMessage(),
                    unreadable);
        }
    }

    static List<String> keys() {
        return List.of("enabled", "display", "maximum", "regeneration", "period-ms", "starts-full");
    }
}
