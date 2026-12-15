package com.uxplima.skills.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToIntFunction;

public final class SkillCatalogue {

    private final Map<SkillId, Skill> skills;
    private final Map<AbilityId, Ability> abilities;
    private final Map<StatId, Stat> stats;
    private final Map<AbilityId, SkillId> abilityOwners;
    private final AbilityConflicts conflicts;
    private final List<String> problems;

    private SkillCatalogue(
            Map<SkillId, Skill> skills,
            Map<AbilityId, Ability> abilities,
            Map<StatId, Stat> stats,
            Map<AbilityId, SkillId> abilityOwners,
            AbilityConflicts conflicts,
            List<String> problems) {
        this.skills = skills;
        this.abilities = abilities;
        this.stats = stats;
        this.abilityOwners = abilityOwners;
        this.conflicts = conflicts;
        this.problems = problems;
    }

    public static SkillCatalogue empty() {
        return new SkillCatalogue(Map.of(), Map.of(), Map.of(), Map.of(), AbilityConflicts.none(), List.of());
    }

    public static SkillCatalogue of(List<Skill> skills, List<Ability> abilities, List<Stat> stats) {
        return of(skills, abilities, stats, List.of());
    }

    public static SkillCatalogue of(
            List<Skill> skills, List<Ability> abilities, List<Stat> stats, List<String> alreadyFound) {
        Objects.requireNonNull(alreadyFound, "alreadyFound");
        Objects.requireNonNull(skills, "skills");
        Objects.requireNonNull(abilities, "abilities");
        Objects.requireNonNull(stats, "stats");

        Map<AbilityId, Ability> abilitiesById = new LinkedHashMap<>();
        for (Ability ability : abilities) {
            abilitiesById.put(ability.id(), ability);
        }
        Map<StatId, Stat> statsById = new LinkedHashMap<>();
        for (Stat stat : drawnInOrder(
                stats, stat -> stat.display().menuSlot(), stat -> stat.id().value())) {
            statsById.put(stat.id(), stat);
        }

        List<String> problems = new ArrayList<>(alreadyFound);
        Map<SkillId, Skill> skillsById = new LinkedHashMap<>();
        Map<AbilityId, SkillId> owners = new LinkedHashMap<>();
        for (Skill skill : drawnInOrder(
                skills, skill -> skill.display().menuSlot(), skill -> skill.id().value())) {
            skillsById.put(skill.id(), skill);
            checkNames(skill, abilitiesById, statsById, owners, problems);
        }

        return new SkillCatalogue(
                frozen(skillsById),
                frozen(abilitiesById),
                frozen(statsById),
                frozen(owners),
                AbilityConflicts.of(abilitiesById.values()),
                List.copyOf(problems));
    }

    private static <T> List<T> drawnInOrder(List<T> content, ToIntFunction<T> slot, Function<T, String> id) {
        List<T> sorted = new ArrayList<>(content);
        sorted.sort(Comparator.comparingInt(slot).thenComparing(id));
        return sorted;
    }

    private static <K, V> Map<K, V> frozen(Map<K, V> entries) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }

    private static void checkNames(
            Skill skill,
            Map<AbilityId, Ability> abilities,
            Map<StatId, Stat> stats,
            Map<AbilityId, SkillId> owners,
            List<String> problems) {
        for (AbilityId ability : skill.abilities()) {
            if (!abilities.containsKey(ability)) {
                problems.add("skill " + skill.id() + " lists the ability " + ability
                        + ", and no file under abilities/ declares one");
                continue;
            }
            SkillId already = owners.putIfAbsent(ability, skill.id());
            if (already != null) {
                problems.add("the ability " + ability + " is listed by both " + already + " and " + skill.id()
                        + "; an ability belongs to one skill at a time");
            }
        }
        for (StatId stat : skill.statPoints().keySet()) {
            if (!stats.containsKey(stat)) {
                problems.add(
                        "skill " + skill.id() + " pays the stat " + stat + ", and no file under stats/ declares one");
            }
        }
    }

    public List<String> problems() {
        return problems;
    }

    public List<Skill> allSkills() {
        return List.copyOf(skills.values());
    }

    public List<Skill> enabledSkills() {
        List<Skill> found = new ArrayList<>(skills.size());
        for (Skill skill : skills.values()) {
            if (skill.enabled()) {
                found.add(skill);
            }
        }
        return List.copyOf(found);
    }

    public Optional<Skill> skill(SkillId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(skills.get(id));
    }

    public Optional<Ability> ability(AbilityId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(abilities.get(id));
    }

    public Optional<Stat> stat(StatId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(stats.get(id));
    }

    public List<Stat> allStats() {
        return List.copyOf(stats.values());
    }

    public List<Stat> enabledStats() {
        List<Stat> found = new ArrayList<>(stats.size());
        for (Stat stat : stats.values()) {
            if (stat.enabled()) {
                found.add(stat);
            }
        }
        return List.copyOf(found);
    }

    public List<Ability> allAbilities() {
        return List.copyOf(abilities.values());
    }

    public Optional<SkillId> ownerOf(AbilityId ability) {
        Objects.requireNonNull(ability, "ability");
        return Optional.ofNullable(abilityOwners.get(ability));
    }

    public List<Ability> abilitiesOf(SkillId skill) {
        Objects.requireNonNull(skill, "skill");
        Skill found = skills.get(skill);
        if (found == null) {
            return List.of();
        }
        List<Ability> listed = new ArrayList<>(found.abilities().size());
        for (AbilityId id : found.abilities()) {
            Ability ability = abilities.get(id);
            if (ability != null) {
                listed.add(ability);
            }
        }
        return List.copyOf(listed);
    }

    public AbilityConflicts conflicts() {
        return conflicts;
    }

    public int totalLevel(Map<SkillId, Long> experience) {
        Objects.requireNonNull(experience, "experience");
        int total = 0;
        for (Skill skill : skills.values()) {
            if (!skill.enabled()) {
                continue;
            }
            total += skill.levelFor(experience.getOrDefault(skill.id(), 0L));
        }
        return total;
    }

    public int enabledCount() {
        return enabledSkills().size();
    }
}
