package com.uxplima.skills.domain.source;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.SkillId;
import org.jspecify.annotations.Nullable;

public final class SourceTable {

    private final SkillId skill;
    private final List<XpSource> all;
    private final Map<SourceType, Map<String, List<XpSource>>> byKey;
    private final Map<SourceType, List<XpSource>> loose;

    private SourceTable(
            SkillId skill,
            List<XpSource> all,
            Map<SourceType, Map<String, List<XpSource>>> byKey,
            Map<SourceType, List<XpSource>> loose) {
        this.skill = skill;
        this.all = all;
        this.byKey = byKey;
        this.loose = loose;
    }

    public static SourceTable empty(SkillId skill) {
        return new SourceTable(
                Objects.requireNonNull(skill, "skill"),
                List.of(),
                new EnumMap<>(SourceType.class),
                new EnumMap<>(SourceType.class));
    }

    public static SourceTable of(SkillId skill, List<XpSource> sources) {
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(sources, "sources");
        Map<SourceType, Map<String, List<XpSource>>> byKey = new EnumMap<>(SourceType.class);
        Map<SourceType, List<XpSource>> loose = new EnumMap<>(SourceType.class);
        for (XpSource source : sources) {
            index(source, byKey, loose);
        }
        return new SourceTable(skill, List.copyOf(sources), byKey, loose);
    }

    private static void index(
            XpSource source,
            Map<SourceType, Map<String, List<XpSource>>> byKey,
            Map<SourceType, List<XpSource>> loose) {
        boolean exact = !source.match().keys().isEmpty();
        for (String key : source.match().keys()) {
            if (key.indexOf('*') >= 0) {
                exact = false;
                break;
            }
        }
        if (!exact) {
            loose.computeIfAbsent(source.type(), ignored -> new ArrayList<>()).add(source);
            return;
        }
        Map<String, List<XpSource>> keys = byKey.computeIfAbsent(source.type(), ignored -> new HashMap<>());
        for (String key : source.match().keys()) {
            keys.computeIfAbsent(key, ignored -> new ArrayList<>()).add(source);
        }
    }

    public SkillId skill() {
        return skill;
    }

    public List<XpSource> all() {
        return all;
    }

    public int size() {
        return all.size();
    }

    public Optional<XpSource> match(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        Map<String, List<XpSource>> keys = byKey.get(occurrence.type());
        if (keys != null) {
            Optional<XpSource> found = firstMatch(keys.get(occurrence.key()), occurrence);
            if (found.isPresent()) {
                return found;
            }
        }
        return firstMatch(loose.get(occurrence.type()), occurrence);
    }

    private static Optional<XpSource> firstMatch(@Nullable List<XpSource> candidates, Occurrence occurrence) {
        if (candidates == null) {
            return Optional.empty();
        }
        for (XpSource source : candidates) {
            if (source.match().matches(occurrence)) {
                return Optional.of(source);
            }
        }
        return Optional.empty();
    }

    public boolean coversKey(SourceType type, String key) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(key, "key");
        String wanted = key.toUpperCase(java.util.Locale.ROOT);
        Map<String, List<XpSource>> keys = byKey.get(type);
        if (keys != null && keys.containsKey(wanted)) {
            return true;
        }
        List<XpSource> loose = this.loose.get(type);
        if (loose == null) {
            return false;
        }
        for (XpSource source : loose) {
            if (source.match().keys().isEmpty() || matchesKey(source, wanted)) {
                return true;
            }
        }
        return false;
    }

    public Optional<XpSource> withSupport(SourceType type, String key, String face) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(face, "face");
        String wanted = key.toUpperCase(java.util.Locale.ROOT);
        String direction = face.toUpperCase(java.util.Locale.ROOT);
        for (XpSource source : all) {
            if (source.type() != type) {
                continue;
            }
            if (!source.match().support().filter(direction::equals).isPresent()) {
                continue;
            }
            if (matchesKey(source, wanted)) {
                return Optional.of(source);
            }
        }
        return Optional.empty();
    }

    private static boolean matchesKey(XpSource source, String key) {
        return source.match().keys().contains(key)
                || source.match().keys().stream()
                        .anyMatch(pattern -> pattern.indexOf('*') >= 0 && ItemFilter.matches(pattern, key));
    }

    public boolean handles(SourceType type) {
        Objects.requireNonNull(type, "type");
        return byKey.containsKey(type) || loose.containsKey(type);
    }
}
