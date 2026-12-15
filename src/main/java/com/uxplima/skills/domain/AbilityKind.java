package com.uxplima.skills.domain;

import java.util.Locale;
import java.util.Optional;

public enum AbilityKind {
    DOUBLE_DROP(Value.CHANCE),

    TOOL_SAVING(Value.CHANCE),

    VEIN_MINER(Value.BLOCKS),

    TREE_FELLER(Value.BLOCKS),

    WIDE_DIG(Value.BLOCKS),

    AUTO_REPLANT(Value.CHANCE),

    HERD_MASTER(Value.CHANCE),

    TREASURE_HUNTER(Value.CHANCE),

    QUICK_BITE(Value.CHANCE),

    CRITICAL_STRIKE(Value.MULTIPLIER),

    BLEED(Value.FLAT),

    LIFE_STEAL(Value.FLAT),

    PIERCE(Value.MULTIPLIER),

    ARROW_RETRIEVAL(Value.CHANCE),

    DAZE(Value.CHANCE),

    THICK_SKIN(Value.CHANCE),

    SHIELD_WALL(Value.CHANCE),

    SECOND_WIND(Value.FLAT),

    SWIFT(Value.CHANCE),

    SOFT_LANDING(Value.CHANCE),

    DEEP_LUNGS(Value.CHANCE),

    POTION_MASTER(Value.CHANCE),

    FRUGAL_BREWER(Value.CHANCE),

    ARCANE_SAVING(Value.CHANCE),

    ANVIL_SAVING(Value.CHANCE);

    public enum Value {
        CHANCE,

        MULTIPLIER,

        FLAT,

        BLOCKS
    }

    private final Value value;

    AbilityKind(Value value) {
        this.value = value;
    }

    public Value value() {
        return value;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<AbilityKind> named(String text) {
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (AbilityKind kind : values()) {
            if (kind.name().equals(wanted)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }

    public static String listed() {
        StringBuilder text = new StringBuilder();
        for (AbilityKind kind : values()) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(kind.key());
        }
        return text.toString();
    }
}
