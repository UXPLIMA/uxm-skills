package com.uxplima.skills.adapter.outbound.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.skills.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.Capstone;
import com.uxplima.skills.domain.CurvePreset;
import com.uxplima.skills.domain.Gates;
import com.uxplima.skills.domain.LevelCurve;
import com.uxplima.skills.domain.LevelSeries;
import com.uxplima.skills.domain.Loot;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.StatId;
import org.spongepowered.configurate.ConfigurationNode;

final class SkillFileReader {

    private static final CurvePreset DEFAULT_PRESET = CurvePreset.SLOW_LATE;

    private static final int DEFAULT_MAXIMUM_LEVEL = 100;

    private final String fallbackLanguage;

    private final CurrencyCheck currencies;

    SkillFileReader(String fallbackLanguage, CurrencyCheck currencies) {
        this.fallbackLanguage = Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
    }

    Skill read(SkillId id, ConfigurationNode root, LevelSeries defaultCurve) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(defaultCurve, "defaultCurve");
        int maximumLevel = root.node("maximum-level").getInt(DEFAULT_MAXIMUM_LEVEL);
        List<String> earnConditions = Nodes.strings(root.node("earn-conditions"));
        Gates gates = gates(root.node("gates"));
        Capstone capstone = capstone(root.node("capstone"));
        List<String> wrong = new ArrayList<>();
        checkConditions(wrong, "earn-conditions", earnConditions);
        for (Map.Entry<String, List<String>> block : gates.blocks().entrySet()) {
            checkConditions(wrong, "gates.blocks." + block.getKey(), block.getValue());
        }
        checkActions(wrong, "capstone.actions", capstone.actions());
        if (!wrong.isEmpty()) {
            throw new FileProblems(wrong);
        }
        return new Skill(
                id,
                Nodes.display(root.node("display"), fallbackLanguage, id.value(), "BOOK", 0),
                root.node("enabled").getBoolean(true),
                LevelCurve.of(maximumLevel, SeriesReader.read(root.node("curve"), defaultCurve)),
                statPoints(root.node("stat-points"), id),
                abilities(root.node("abilities")),
                root.node("sources").getString(id.value()),
                earnConditions,
                capstone,
                gates,
                loot(root.node("loot")));
    }

    private void checkConditions(List<String> found, String key, List<String> lines) {
        for (String line : lines) {
            currencies.problemInCondition(line).ifPresent(problem -> found.add(key + " " + problem));
        }
    }

    private void checkActions(List<String> found, String key, List<String> lines) {
        for (String line : lines) {
            currencies.problemInAction(line).ifPresent(problem -> found.add(key + " " + problem));
        }
    }

    static LevelSeries shippedCurve() {
        return DEFAULT_PRESET.series();
    }

    private Map<StatId, LevelSeries> statPoints(ConfigurationNode node, SkillId skill) {
        Map<StatId, LevelSeries> points = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> child :
                node.childrenMap().entrySet()) {
            StatId stat = statIdOf(String.valueOf(child.getKey()), skill);
            SeriesReader.readOptional(child.getValue()).ifPresent(series -> points.put(stat, series));
        }
        return points;
    }

    private static StatId statIdOf(String key, SkillId skill) {
        try {
            return StatId.of(key);
        } catch (IllegalArgumentException badName) {
            throw new IllegalArgumentException(
                    "skill " + skill + " pays a stat named " + key + ", which is not a stat name", badName);
        }
    }

    private static List<AbilityId> abilities(ConfigurationNode node) {
        List<String> names = Nodes.identifiers(node);
        List<AbilityId> ids = new ArrayList<>(names.size());
        for (String name : names) {
            ids.add(AbilityId.of(name));
        }
        return List.copyOf(ids);
    }

    private static Gates gates(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Gates.none();
        }
        Map<String, Integer> items = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.node("items").childrenMap().entrySet()) {
            items.put(String.valueOf(entry.getKey()), entry.getValue().getInt(1));
        }
        Map<String, List<String>> blocks = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.node("blocks").childrenMap().entrySet()) {
            blocks.put(String.valueOf(entry.getKey()), Nodes.strings(entry.getValue()));
        }
        return new Gates(items, blocks);
    }

    private static Loot loot(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Loot.none();
        }
        List<Loot.Pool> pools = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> pool :
                node.childrenMap().entrySet()) {
            pools.add(poolOf(String.valueOf(pool.getKey()), pool.getValue()));
        }
        return new Loot(pools);
    }

    private static Loot.Pool poolOf(String id, ConfigurationNode node) {
        List<Loot.Entry> entries = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.node("entries").childrenMap().entrySet()) {
            ConfigurationNode written = entry.getValue();
            entries.add(new Loot.Entry(
                    written.node("item").getString(String.valueOf(entry.getKey())),
                    written.node("amount").getInt(1),
                    written.node("weight").getDouble(1.0d)));
        }
        return new Loot.Pool(
                id.toLowerCase(java.util.Locale.ROOT),
                node.node("chance").getDouble(0.0d),
                new java.util.LinkedHashSet<>(Nodes.strings(node.node("sources"))),
                node.node("luck").getDouble(0.0d),
                entries);
    }

    private Capstone capstone(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Capstone.none();
        }
        Capstone read = new Capstone(
                Nodes.localised(node.node("badge"), fallbackLanguage, ""), Nodes.strings(node.node("actions")));
        return read.isEmpty() ? Capstone.none() : read;
    }
}
