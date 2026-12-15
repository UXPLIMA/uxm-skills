package com.uxplima.skills.domain;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record Loot(List<Pool> pools) {

    private static final Loot NONE = new Loot(List.of());

    public Loot {
        Objects.requireNonNull(pools, "pools");
        pools = List.copyOf(pools);
    }

    public static Loot none() {
        return NONE;
    }

    public boolean isEmpty() {
        return pools.isEmpty();
    }

    public List<Pool> poolsFor(String source) {
        Objects.requireNonNull(source, "source");
        List<Pool> found = new java.util.ArrayList<>(1);
        for (Pool pool : pools) {
            if (pool.covers(source)) {
                found.add(pool);
            }
        }
        return List.copyOf(found);
    }

    public record Pool(String id, double chance, Set<String> sources, double luck, List<Entry> entries) {

        public Pool {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(sources, "sources");
            Objects.requireNonNull(entries, "entries");
            if (!Double.isFinite(chance) || chance < 0.0d || chance > 1.0d) {
                throw new IllegalArgumentException("a pool chance is between 0.0 and 1.0, got: " + chance);
            }
            if (!Double.isFinite(luck) || luck < 0.0d) {
                throw new IllegalArgumentException("a luck scaling must be finite and at or above zero");
            }
            sources = lower(sources);
            entries = List.copyOf(entries);
        }

        public boolean covers(String source) {
            return sources.isEmpty() || sources.contains(source.toLowerCase(Locale.ROOT));
        }

        public double chanceFor(double luckHeld) {
            return Math.min(1.0d, chance + luck * Math.max(0.0d, luckHeld));
        }

        public Optional<Entry> roll(double luckHeld, double rollForChance, double rollForEntry) {
            if (entries.isEmpty() || rollForChance >= chanceFor(luckHeld)) {
                return Optional.empty();
            }
            double total = 0.0d;
            for (Entry entry : entries) {
                total += entry.weight();
            }
            if (total <= 0.0d) {
                return Optional.empty();
            }
            double wanted = rollForEntry * total;
            double walked = 0.0d;
            for (Entry entry : entries) {
                walked += entry.weight();
                if (wanted < walked) {
                    return Optional.of(entry);
                }
            }
            return Optional.of(entries.get(entries.size() - 1));
        }

        private static Set<String> lower(Set<String> names) {
            Set<String> found = new java.util.LinkedHashSet<>(names.size());
            for (String name : names) {
                found.add(name.trim().toLowerCase(Locale.ROOT));
            }
            return Set.copyOf(found);
        }
    }

    public record Entry(String item, int amount, double weight) {

        public Entry {
            Objects.requireNonNull(item, "item");
            item = item.trim().toUpperCase(Locale.ROOT);
            if (amount < 1) {
                throw new IllegalArgumentException("a loot entry gives at least one, got: " + amount);
            }
            if (!Double.isFinite(weight) || weight < 0.0d) {
                throw new IllegalArgumentException("a weight must be finite and at or above zero");
            }
        }
    }
}
