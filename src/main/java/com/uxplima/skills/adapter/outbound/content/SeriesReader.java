package com.uxplima.skills.adapter.outbound.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.CurvePreset;
import com.uxplima.skills.domain.LevelSeries;
import org.spongepowered.configurate.ConfigurationNode;

final class SeriesReader {

    private SeriesReader() {}

    static LevelSeries read(ConfigurationNode node, LevelSeries fallback) {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(fallback, "fallback");
        return readOptional(node).orElse(fallback);
    }

    static Optional<LevelSeries> readOptional(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        if (node.virtual() || node.empty()) {
            return Optional.empty();
        }
        if (node.isList()) {
            return Optional.of(new LevelSeries.Literal(numbers(node)));
        }
        if (node.isMap()) {
            return Optional.of(fromBlock(node));
        }
        return Optional.of(fromScalar(node));
    }

    private static LevelSeries fromScalar(ConfigurationNode node) {
        Object raw = node.raw();
        if (raw instanceof Number number) {
            return LevelSeries.flat(number.doubleValue());
        }
        String written = String.valueOf(raw).trim();
        try {
            return LevelSeries.flat(Double.parseDouble(written));
        } catch (NumberFormatException notANumber) {
            return LevelSeries.of(written);
        }
    }

    private static LevelSeries fromBlock(ConfigurationNode node) {
        ConfigurationNode values = node.node("values");
        if (!values.virtual() && !values.empty()) {
            return new LevelSeries.Literal(numbers(values));
        }
        Map<String, Double> constants = constantsOf(node);
        ConfigurationNode formula = node.node("formula");
        if (!formula.virtual() && !formula.empty()) {
            return LevelSeries.of(String.valueOf(formula.raw()).trim(), constants);
        }
        return fromPreset(node, constants);
    }

    private static LevelSeries fromPreset(ConfigurationNode node, Map<String, Double> constants) {
        ConfigurationNode preset = node.node("preset");
        if (preset.virtual() || preset.empty()) {
            throw new IllegalArgumentException("the block " + Nodes.path(node)
                    + " must hold one of formula, preset or values; it holds none of the three");
        }
        String written = String.valueOf(preset.raw());
        CurvePreset named = CurvePreset.named(written)
                .orElseThrow(() -> new IllegalArgumentException("the block " + Nodes.path(node) + " names the preset "
                        + written + ", and the presets are linear, quadratic and slow-late"));
        Double base = constants.get("base");
        return base == null ? named.series() : named.series(base);
    }

    private static Map<String, Double> constantsOf(ConfigurationNode node) {
        Map<String, Double> constants = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> child :
                node.childrenMap().entrySet()) {
            String key = String.valueOf(child.getKey());
            if ("formula".equals(key) || "preset".equals(key) || "values".equals(key)) {
                continue;
            }
            Object raw = child.getValue().raw();
            if (raw instanceof Number number) {
                constants.put(key, number.doubleValue());
                continue;
            }
            throw new IllegalArgumentException("the variable " + Nodes.path(child.getValue())
                    + " must be a number, because a formula does arithmetic with it");
        }
        return constants;
    }

    private static List<Double> numbers(ConfigurationNode node) {
        List<Double> values = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            Object raw = child.raw();
            if (raw instanceof Number number) {
                values.add(number.doubleValue());
                continue;
            }
            try {
                values.add(Double.parseDouble(String.valueOf(raw).trim()));
            } catch (NumberFormatException notANumber) {
                throw new IllegalArgumentException(
                        "the list " + Nodes.path(node) + " holds " + raw + ", which is not a number", notANumber);
            }
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException("the list " + Nodes.path(node) + " must hold at least one number");
        }
        return values;
    }
}
