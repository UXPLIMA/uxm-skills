package com.uxplima.skills.domain.source;

import java.util.Locale;
import java.util.Optional;

public enum SourceType {
    BLOCK_BREAK,

    BLOCK_INTERACT,

    BLOCK_COLLECT,

    ENTITY_KILL,

    ENTITY_DAMAGE,

    DAMAGE_TAKEN,

    DAMAGE_BLOCKED,

    FISHING,

    BREWING,

    ENCHANTING,

    ANVIL_USE,

    GRINDSTONE_USE,

    ITEM_CONSUME,

    POTION_SPLASH,

    MOVEMENT_PULSE,

    ABILITY_USE,

    DISCOVERY;

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<SourceType> named(String text) {
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (SourceType type : values()) {
            if (type.name().equals(wanted)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    public static String listed() {
        StringBuilder text = new StringBuilder();
        for (SourceType type : values()) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(type.key());
        }
        return text.toString();
    }

    public boolean isAboutABlock() {
        return this == BLOCK_BREAK || this == BLOCK_INTERACT || this == BLOCK_COLLECT;
    }
}
