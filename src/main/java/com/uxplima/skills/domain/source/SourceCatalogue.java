package com.uxplima.skills.domain.source;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.skills.domain.SkillId;

public final class SourceCatalogue {

    @FunctionalInterface
    public interface Lookup {

        SourceCatalogue current();
    }

    public record Payer(SkillId skill, XpSource source) {

        public Payer {
            Objects.requireNonNull(skill, "skill");
            Objects.requireNonNull(source, "source");
        }
    }

    private static final List<SourceType> BLOCK_TYPES =
            List.of(SourceType.BLOCK_BREAK, SourceType.BLOCK_INTERACT, SourceType.BLOCK_COLLECT);

    private final Map<SkillId, SourceTable> tables;
    private final Set<SourceType> handled;
    private final List<String> problems;

    private SourceCatalogue(Map<SkillId, SourceTable> tables, Set<SourceType> handled, List<String> problems) {
        this.tables = tables;
        this.handled = handled;
        this.problems = problems;
    }

    public static SourceCatalogue empty() {
        return new SourceCatalogue(Map.of(), EnumSet.noneOf(SourceType.class), List.of());
    }

    public static SourceCatalogue of(Map<SkillId, SourceTable> tables, List<String> problems) {
        Objects.requireNonNull(tables, "tables");
        Objects.requireNonNull(problems, "problems");
        Set<SourceType> handled = EnumSet.noneOf(SourceType.class);
        for (SourceTable table : tables.values()) {
            for (SourceType type : SourceType.values()) {
                if (table.handles(type)) {
                    handled.add(type);
                }
            }
        }
        return new SourceCatalogue(Map.copyOf(new LinkedHashMap<>(tables)), handled, List.copyOf(problems));
    }

    public List<String> problems() {
        return problems;
    }

    public Optional<SourceTable> table(SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        return Optional.ofNullable(tables.get(skill));
    }

    public List<SourceTable> tables() {
        return List.copyOf(tables.values());
    }

    public boolean handles(SourceType type) {
        Objects.requireNonNull(type, "type");
        return handled.contains(type);
    }

    public List<Payer> payersFor(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        if (!handles(occurrence.type())) {
            return List.of();
        }
        List<Payer> payers = new ArrayList<>(2);
        for (Map.Entry<SkillId, SourceTable> entry : tables.entrySet()) {
            entry.getValue().match(occurrence).ifPresent(source -> payers.add(new Payer(entry.getKey(), source)));
        }
        return List.copyOf(payers);
    }

    public boolean paysForBlock(String material) {
        Objects.requireNonNull(material, "material");
        for (SourceType type : BLOCK_TYPES) {
            for (SourceTable table : tables.values()) {
                if (table.coversKey(type, material)) {
                    return true;
                }
            }
        }
        return false;
    }

    public Optional<XpSource> supportedBy(String material, String face) {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(face, "face");
        for (SourceTable table : tables.values()) {
            Optional<XpSource> found = table.withSupport(SourceType.BLOCK_BREAK, material, face);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    public boolean hasAfterStates(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        for (Payer payer : payersFor(occurrence)) {
            if (!payer.source().match().afterStates().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean afterStatesHold(Occurrence before, Occurrence after) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        for (Payer payer : payersFor(before)) {
            if (!payer.source().match().afterStates().matches(after.states())) {
                return false;
            }
        }
        return true;
    }

    public int size() {
        int total = 0;
        for (SourceTable table : tables.values()) {
            total += table.size();
        }
        return total;
    }
}
