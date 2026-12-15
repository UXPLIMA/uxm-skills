package com.uxplima.skills.domain;

import java.util.Locale;
import java.util.Optional;

public enum Trait {
    MELEE_DAMAGE(Scale.FACTOR),

    RANGED_DAMAGE(Scale.FACTOR),

    DAMAGE_TAKEN(Scale.FACTOR),

    BLOCK_STRENGTH(Scale.FACTOR),

    CRITICAL_CHANCE(Scale.CHANCE),

    DOUBLE_DROP_CHANCE(Scale.CHANCE),

    TOOL_SAVING_CHANCE(Scale.CHANCE),

    REPLANT_CHANCE(Scale.CHANCE),

    MINING_SPEED(Scale.FACTOR),

    FISHING_LUCK(Scale.FLAT),

    POTION_DURATION(Scale.FACTOR),

    ENCHANTING_COST(Scale.FACTOR),

    ANVIL_COST(Scale.FACTOR),

    EXPERIENCE_GAIN(Scale.FACTOR),

    STAMINA(Scale.FACTOR),

    EXTRA_HEALTH(Scale.FLAT);

    public enum Scale {
        FACTOR(1.0d),

        CHANCE(0.0d),

        FLAT(0.0d);

        private final double neutral;

        Scale(double neutral) {
            this.neutral = neutral;
        }

        public double neutral() {
            return neutral;
        }
    }

    private final Scale scale;

    Trait(Scale scale) {
        this.scale = scale;
    }

    public Scale scale() {
        return scale;
    }

    public double neutral() {
        return scale.neutral();
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<Trait> named(String text) {
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (Trait trait : values()) {
            if (trait.name().equals(wanted)) {
                return Optional.of(trait);
            }
        }
        return Optional.empty();
    }
}
