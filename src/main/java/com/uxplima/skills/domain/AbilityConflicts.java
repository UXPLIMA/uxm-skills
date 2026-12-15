package com.uxplima.skills.domain;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class AbilityConflicts {

    private final Map<AbilityId, Set<AbilityId>> table;

    private AbilityConflicts(Map<AbilityId, Set<AbilityId>> table) {
        this.table = table;
    }

    public static AbilityConflicts none() {
        return new AbilityConflicts(Map.of());
    }

    public static AbilityConflicts of(Collection<Ability> abilities) {
        Objects.requireNonNull(abilities, "abilities");
        Map<AbilityId, Set<AbilityId>> built = new HashMap<>();
        for (Ability ability : abilities) {
            for (AbilityId other : ability.conflicts()) {
                built.computeIfAbsent(ability.id(), ignored -> new LinkedHashSet<>())
                        .add(other);
                built.computeIfAbsent(other, ignored -> new LinkedHashSet<>()).add(ability.id());
            }
        }
        Map<AbilityId, Set<AbilityId>> frozen = new HashMap<>();
        built.forEach((id, others) -> frozen.put(id, Set.copyOf(others)));
        return new AbilityConflicts(Map.copyOf(frozen));
    }

    public Set<AbilityId> against(AbilityId ability) {
        Objects.requireNonNull(ability, "ability");
        return table.getOrDefault(ability, Set.of());
    }

    public boolean conflict(AbilityId one, AbilityId other) {
        Objects.requireNonNull(one, "one");
        Objects.requireNonNull(other, "other");
        return against(one).contains(other);
    }

    public Set<AbilityId> suppressed(Map<AbilityId, Integer> unlocked) {
        Objects.requireNonNull(unlocked, "unlocked");
        Set<AbilityId> blocked = new HashSet<>();
        for (Map.Entry<AbilityId, Integer> candidate : unlocked.entrySet()) {
            for (AbilityId other : against(candidate.getKey())) {
                Integer otherAt = unlocked.get(other);
                if (otherAt == null || blocked.contains(other)) {
                    continue;
                }
                if (wins(other, otherAt, candidate.getKey(), candidate.getValue())) {
                    blocked.add(candidate.getKey());
                }
            }
        }
        return Set.copyOf(blocked);
    }

    private static boolean wins(AbilityId other, int otherAt, AbilityId candidate, int candidateAt) {
        if (otherAt != candidateAt) {
            return otherAt < candidateAt;
        }
        return other.compareTo(candidate) < 0;
    }

    public int size() {
        return table.size();
    }
}
