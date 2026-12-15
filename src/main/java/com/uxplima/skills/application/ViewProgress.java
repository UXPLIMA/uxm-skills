package com.uxplima.skills.application;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.skills.application.port.AbilityLevels;
import com.uxplima.skills.application.port.MultiplierSource;
import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.application.port.StatModifiers;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.LevelCurve;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;
import com.uxplima.skills.domain.Stat;
import com.uxplima.skills.domain.StatId;
import com.uxplima.skills.domain.Trait;

public final class ViewProgress {

    public record SkillView(
            Skill skill,
            long experience,
            int level,
            long into,
            long toNext,
            long cost,
            double percent,
            double multiplier,
            boolean finished) {

        public SkillView {
            Objects.requireNonNull(skill, "skill");
        }

        public SkillId id() {
            return skill.id();
        }
    }

    public record StatView(
            Stat stat,
            int points,
            double base,
            double value,
            Map<Trait, Double> traits,
            Map<SkillId, Integer> from,
            Map<String, Double> modifiers) {

        public StatView {
            Objects.requireNonNull(stat, "stat");
            traits = Map.copyOf(Objects.requireNonNull(traits, "traits"));
            from = Map.copyOf(Objects.requireNonNull(from, "from"));
            modifiers = Map.copyOf(Objects.requireNonNull(modifiers, "modifiers"));
        }
    }

    public record AbilityView(Ability ability, int level, double value, boolean unlocked, boolean suppressed) {

        public AbilityView {
            Objects.requireNonNull(ability, "ability");
        }
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final MultiplierSource multipliers;

    private final AbilityLevels levels;

    private final StatModifiers modifiers;

    public ViewProgress(
            RulesSource rules, ProgressRepository repository, MultiplierSource multipliers, StatModifiers modifiers) {
        this(rules, repository, multipliers, modifiers, AbilityLevels.fromTheFile());
    }

    public ViewProgress(
            RulesSource rules,
            ProgressRepository repository,
            MultiplierSource multipliers,
            StatModifiers modifiers,
            AbilityLevels levels) {
        this.levels = Objects.requireNonNull(levels, "levels");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.multipliers = Objects.requireNonNull(multipliers, "multipliers");
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
    }

    public List<SkillView> all(UUID player) {
        Objects.requireNonNull(player, "player");
        List<SkillView> views = new ArrayList<>();
        for (Skill skill : rules.catalogue().enabledSkills()) {
            views.add(viewOf(player, skill));
        }
        return List.copyOf(views);
    }

    public Optional<SkillView> of(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        return rules.catalogue().skill(skill).filter(Skill::enabled).map(found -> viewOf(player, found));
    }

    private SkillView viewOf(UUID player, Skill skill) {
        SkillProgress progress = repository.find(player, skill.id());
        LevelCurve curve = skill.curve();
        long experience = progress.experience();
        int level = curve.levelFor(experience);
        return new SkillView(
                skill,
                experience,
                level,
                curve.progressInto(experience),
                curve.remainingToNext(experience),
                curve.costOf(level),
                curve.fractionInto(experience) * 100.0d,
                multipliers.forSkill(player, skill.id()),
                progress.isAtMaximum(curve));
    }

    public int totalLevel(UUID player) {
        Objects.requireNonNull(player, "player");
        Map<SkillId, Long> experience = new LinkedHashMap<>();
        for (Map.Entry<SkillId, SkillProgress> row : repository.findAll(player).entrySet()) {
            experience.put(row.getKey(), row.getValue().experience());
        }
        return rules.catalogue().totalLevel(experience);
    }

    public List<StatView> stats(UUID player) {
        Objects.requireNonNull(player, "player");
        SkillCatalogue catalogue = rules.catalogue();
        List<Stat> enabled = catalogue.enabledStats();
        Map<StatId, List<StatModifiers.Entry>> added =
                modifiers.of(player, enabled.stream().map(Stat::id).toList());
        List<StatView> views = new ArrayList<>();
        for (Stat stat : enabled) {
            views.add(statOf(player, catalogue, stat, added.getOrDefault(stat.id(), List.of())));
        }
        return List.copyOf(views);
    }

    public Optional<StatView> stat(UUID player, StatId stat) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(stat, "stat");
        SkillCatalogue catalogue = rules.catalogue();
        return catalogue
                .stat(stat)
                .filter(Stat::enabled)
                .map(found -> statOf(player, catalogue, found, modifiers.of(player, found.id())));
    }

    private StatView statOf(UUID player, SkillCatalogue catalogue, Stat stat, List<StatModifiers.Entry> addedToIt) {
        Map<SkillId, Integer> from = new LinkedHashMap<>();
        int points = 0;
        for (Skill skill : catalogue.enabledSkills()) {
            int level = skill.levelFor(repository.find(player, skill.id()).experience());
            Integer paid = skill.statPointsAt(level).get(stat.id());
            if (paid != null && paid > 0) {
                from.put(skill.id(), paid);
                points += paid;
            }
        }
        double base = stat.valueAt(points);
        Map<String, Double> added = new LinkedHashMap<>();
        double value = base;
        for (StatModifiers.Entry entry : addedToIt) {
            added.merge(entry.id(), entry.amount(), Double::sum);
            value += entry.amount();
        }
        Map<Trait, Double> traits = new LinkedHashMap<>();
        for (Stat.TraitLink link : stat.traits()) {
            traits.put(link.trait(), link.contribution(value));
        }
        return new StatView(stat, points, base, value, traits, from, added);
    }

    public List<AbilityView> abilities(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        SkillCatalogue catalogue = rules.catalogue();
        Optional<Skill> found = catalogue.skill(skill);
        if (found.isEmpty()) {
            return List.of();
        }
        int level = found.get().levelFor(heldBy(player, skill).experience());
        Set<AbilityId> suppressed = catalogue.conflicts().suppressed(unlockedLevels(player, catalogue));
        List<AbilityView> views = new ArrayList<>();
        for (Ability ability : catalogue.abilitiesOf(skill)) {
            int at = levels.levelOf(player, ability, level);
            views.add(new AbilityView(
                    ability, at, ability.valueAt(at), ability.isUnlockedAt(level), suppressed.contains(ability.id())));
        }
        return List.copyOf(views);
    }

    private Map<AbilityId, Integer> unlockedLevels(UUID player, SkillCatalogue catalogue) {
        Map<AbilityId, Integer> open = new LinkedHashMap<>();
        for (Skill skill : catalogue.enabledSkills()) {
            int level = skill.levelFor(heldBy(player, skill.id()).experience());
            for (Ability ability : catalogue.abilitiesOf(skill.id())) {
                if (ability.isUnlockedAt(level)) {
                    open.put(ability.id(), ability.unlockLevel());
                }
            }
        }
        return open;
    }

    public double abilityValue(UUID player, AbilityId ability) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ability, "ability");
        SkillCatalogue catalogue = rules.catalogue();
        Optional<Ability> found = catalogue.ability(ability).filter(Ability::enabled);
        if (found.isEmpty()) {
            return 0.0d;
        }
        Optional<SkillId> owner = catalogue.ownerOf(ability);
        if (owner.isEmpty()) {
            return 0.0d;
        }
        Optional<Skill> skill = catalogue.skill(owner.get()).filter(Skill::enabled);
        if (skill.isEmpty()) {
            return 0.0d;
        }
        int level = skill.get().levelFor(repository.find(player, owner.get()).experience());
        if (catalogue.conflicts().suppressed(unlockedLevels(player, catalogue)).contains(ability)) {
            return 0.0d;
        }
        return found.get().valueAt(levels.levelOf(player, found.get(), level));
    }

    public double traitValue(UUID player, Trait trait) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(trait, "trait");
        double total = trait.neutral();
        boolean any = false;
        for (StatView view : stats(player)) {
            Double contribution = view.traits().get(trait);
            if (contribution == null) {
                continue;
            }
            any = true;
            total = trait.scale() == Trait.Scale.FACTOR ? total * contribution : total + contribution;
        }
        return any ? total : trait.neutral();
    }

    private SkillProgress heldBy(UUID player, SkillId skill) {
        return repository.peek(player, skill).orElseGet(() -> SkillProgress.empty(player, skill));
    }
}
