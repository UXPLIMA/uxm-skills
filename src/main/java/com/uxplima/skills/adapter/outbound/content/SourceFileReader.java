package com.uxplima.skills.adapter.outbound.content;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.expression.Expression;
import com.uxplima.skills.domain.source.BlockStates;
import com.uxplima.skills.domain.source.ItemFilter;
import com.uxplima.skills.domain.source.SourceTable;
import com.uxplima.skills.domain.source.SourceType;
import com.uxplima.skills.domain.source.XpSource;
import org.spongepowered.configurate.ConfigurationNode;

final class SourceFileReader {

    private static final String CATEGORY_MARK = "@";

    private final Map<String, Set<String>> sharedCategories;

    SourceFileReader(Map<String, Set<String>> sharedCategories) {
        this.sharedCategories = Map.copyOf(Objects.requireNonNull(sharedCategories, "sharedCategories"));
    }

    SourceTable read(SkillId skill, ConfigurationNode root) {
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(root, "root");
        Map<String, Set<String>> categories = categoriesOf(root);
        ConfigurationNode defaults = root.node("default");
        List<XpSource> sources = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node("sources").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT);
            sources.add(one(skill, id, merged(entry.getValue(), defaults), categories));
        }
        return SourceTable.of(skill, sources);
    }

    private static ConfigurationNode merged(ConfigurationNode entry, ConfigurationNode defaults) {
        if (defaults.virtual() || defaults.empty()) {
            return entry;
        }
        return entry.copy().mergeFrom(defaults);
    }

    private XpSource one(SkillId skill, String id, ConfigurationNode node, Map<String, Set<String>> categories) {
        SourceType type = typeOf(node.node("type"), skill, id);
        return new XpSource(id, type, match(node, categories), payout(node));
    }

    private static SourceType typeOf(ConfigurationNode node, SkillId skill, String id) {
        String written = node.virtual() || node.empty() ? SourceType.BLOCK_BREAK.key() : String.valueOf(node.raw());
        return SourceType.named(written)
                .orElseThrow(() -> new IllegalArgumentException("the source " + skill + "/" + id + " has type "
                        + written + ", and the types are " + SourceType.listed()));
    }

    private XpSource.Match match(ConfigurationNode node, Map<String, Set<String>> categories) {
        return new XpSource.Match(
                keys(node, categories),
                filter(node.node("tool"), categories),
                states(node.node("states")),
                states(node.node("after-states")),
                text(node.node("support")),
                new LinkedHashSet<>(Nodes.strings(node.node("damage-causes"))),
                XpSource.MobTrigger.named(node.node("trigger").getString("death")),
                node.node("scale-with-health").getBoolean(false));
    }

    private static XpSource.Payout payout(ConfigurationNode node) {
        ConfigurationNode multiplier = node.node("multiplier");
        return new XpSource.Payout(
                node.node("experience").getDouble(1.0d),
                node.node("money").getDouble(0.0d),
                multiplier.virtual() || multiplier.empty()
                        ? Optional.empty()
                        : Optional.of(Expression.parse(
                                String.valueOf(multiplier.raw()).trim())),
                node.node("chance").getDouble(1.0d),
                Duration.ofMillis(node.node("cooldown-ms").getLong(0L)),
                node.node("open-water-multiplier").getDouble(1.0d));
    }

    private Set<String> keys(ConfigurationNode node, Map<String, Set<String>> categories) {
        Set<String> found = new LinkedHashSet<>();
        for (String key : List.of("keys", "blocks", "entities", "items", "motions", "abilities")) {
            found.addAll(expand(Nodes.strings(node.node(key)), categories));
        }
        return found;
    }

    private ItemFilter filter(ConfigurationNode node, Map<String, Set<String>> categories) {
        if (node.virtual() || node.empty()) {
            return ItemFilter.any();
        }
        Set<String> materials = new LinkedHashSet<>(expand(Nodes.strings(node.node("materials")), categories));
        materials.addAll(expand(withMark(Nodes.strings(node.node("categories"))), categories));
        ConfigurationNode model = node.node("custom-model-data");
        return new ItemFilter(
                materials,
                new LinkedHashSet<>(expand(Nodes.strings(node.node("excluded")), categories)),
                node.node("name").getString(""),
                node.node("lore").getString(""),
                model.virtual() || model.empty() ? OptionalInt.empty() : OptionalInt.of(model.getInt()),
                node.node("potion").getString(""));
    }

    private static List<String> withMark(List<String> names) {
        List<String> marked = new ArrayList<>(names.size());
        for (String name : names) {
            marked.add(name.startsWith(CATEGORY_MARK) ? name : CATEGORY_MARK + name);
        }
        return marked;
    }

    private Set<String> expand(List<String> written, Map<String, Set<String>> categories) {
        Set<String> found = new LinkedHashSet<>();
        for (String entry : written) {
            if (!entry.startsWith(CATEGORY_MARK)) {
                found.add(entry.trim().toUpperCase(Locale.ROOT));
                continue;
            }
            String name = entry.substring(CATEGORY_MARK.length()).trim().toLowerCase(Locale.ROOT);
            Set<String> members = categories.get(name);
            if (members == null) {
                throw new IllegalArgumentException("the category " + name
                        + " is named here and declared nowhere; declare it in this file or in config.conf");
            }
            found.addAll(members);
        }
        return found;
    }

    private Map<String, Set<String>> categoriesOf(ConfigurationNode root) {
        Map<String, Set<String>> categories = new LinkedHashMap<>(sharedCategories);
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node("categories").childrenMap().entrySet()) {
            Set<String> members = new LinkedHashSet<>();
            for (String member : Nodes.strings(entry.getValue())) {
                members.add(member.trim().toUpperCase(Locale.ROOT));
            }
            categories.put(String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT), Set.copyOf(members));
        }
        return categories;
    }

    private static BlockStates states(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return BlockStates.none();
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            values.put(
                    String.valueOf(entry.getKey()),
                    String.valueOf(entry.getValue().raw()));
        }
        return new BlockStates(values);
    }

    private static Optional<String> text(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Optional.empty();
        }
        return Optional.of(String.valueOf(node.raw()).trim().toUpperCase(Locale.ROOT));
    }
}
