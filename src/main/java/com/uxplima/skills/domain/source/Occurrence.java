package com.uxplima.skills.domain.source;

import java.util.Objects;
import java.util.Optional;

public record Occurrence(
        SourceType type,
        String key,
        ItemView item,
        BlockStates states,
        Optional<String> damageCause,
        double amount,
        double maximumHealth,
        boolean openWater,
        boolean cancelled) {

    public Occurrence {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(states, "states");
        Objects.requireNonNull(damageCause, "damageCause");
        key = key.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public static Occurrence of(SourceType type, String key) {
        return new Occurrence(
                type, key, ItemView.nothing(), BlockStates.none(), Optional.empty(), 1.0d, 0.0d, false, false);
    }

    public Occurrence withItem(ItemView held) {
        return new Occurrence(type, key, held, states, damageCause, amount, maximumHealth, openWater, cancelled);
    }

    public Occurrence withStates(BlockStates blockStates) {
        return new Occurrence(type, key, item, blockStates, damageCause, amount, maximumHealth, openWater, cancelled);
    }

    public Occurrence withAmount(double value) {
        return new Occurrence(type, key, item, states, damageCause, value, maximumHealth, openWater, cancelled);
    }

    public Occurrence withMaximumHealth(double health) {
        return new Occurrence(type, key, item, states, damageCause, amount, health, openWater, cancelled);
    }

    public Occurrence withDamageCause(String cause) {
        return new Occurrence(
                type,
                key,
                item,
                states,
                Optional.of(cause.trim().toUpperCase(java.util.Locale.ROOT)),
                amount,
                maximumHealth,
                openWater,
                cancelled);
    }

    public Occurrence inOpenWater(boolean open) {
        return new Occurrence(type, key, item, states, damageCause, amount, maximumHealth, open, cancelled);
    }

    public Occurrence cancelledBy(boolean wasCancelled) {
        return new Occurrence(type, key, item, states, damageCause, amount, maximumHealth, openWater, wasCancelled);
    }
}
