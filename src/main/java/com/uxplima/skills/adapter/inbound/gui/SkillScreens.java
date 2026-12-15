package com.uxplima.skills.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Ability;
import com.uxplima.skills.domain.LevelCurve;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.StatId;
import com.uxplima.skills.domain.source.SourceTable;
import com.uxplima.skills.domain.source.XpSource;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class SkillScreens {

    public static final String SKILL = "skill";

    public static final String LEVELS = "levels";

    public static final String SOURCES = "sources";

    public static final String ABILITIES = "abilities";

    public static final int ROWS = 6;

    private final Windows windows;
    private final ViewProgress views;
    private final RulesSource rules;
    private final SkillText text;

    public SkillScreens(MenuBindings bindings, Windows windows, ViewProgress views, RulesSource rules, SkillText text) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.views = Objects.requireNonNull(views, "views");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.text = Objects.requireNonNull(text, "text");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:levels", this::levelRows);
        bindings.list("skills:sources", SkillScreens::sourceRows);
        bindings.list("skills:abilities", this::abilityRows);
        bindings.action("skills:levels", context -> open(context, LEVELS));
        bindings.action("skills:sources", this::openSources);
        bindings.action("skills:abilities", context -> open(context, ABILITIES));
        bindings.action("skills:sort", this::sort);
        bindings.action("skills:open-skill", context -> open(context, SKILL));
        registerValues(bindings);
    }

    public void openSkill(Player player, Skill skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        windows.open(player, SKILL, new Rows.Page.OfSkill(skill));
    }

    public void openLevels(Player player, Skill skill) {
        windows.open(player, LEVELS, new Rows.Page.OfSkill(skill));
    }

    public void openSources(Player player, Skill skill, Rows.Sorter sorter) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(sorter, "sorter");
        List<Rows.SourceRow> rows = new ArrayList<>();
        for (XpSource source :
                rules.sources().table(skill.id()).map(SourceTable::all).orElse(List.of())) {
            rows.add(new Rows.SourceRow(source));
        }
        rows.sort(comparatorFor(sorter));
        windows.open(player, SOURCES, new Rows.Page.Sources(skill, rows, sorter));
    }

    public void openAbilities(Player player, Skill skill) {
        windows.open(player, ABILITIES, new Rows.Page.OfSkill(skill));
    }

    private static Comparator<Rows.SourceRow> comparatorFor(Rows.Sorter sorter) {
        return switch (sorter) {
            case EXPERIENCE ->
                Comparator.comparingDouble(
                                (Rows.SourceRow row) -> row.source().payout().experience())
                        .reversed();
            case NAME -> Comparator.comparing(row -> row.source().id());
            case TYPE ->
                Comparator.comparing((Rows.SourceRow row) -> row.source().type().key())
                        .thenComparing(row -> row.source().id());
        };
    }

    private void open(MenuActionContext context, String window) {
        Rows.skillOf(context.context())
                .ifPresent(skill -> windows.open(context.player(), window, new Rows.Page.OfSkill(skill)));
    }

    private void openSources(MenuActionContext context) {
        Rows.skillOf(context.context())
                .ifPresent(skill -> openSources(context.player(), skill, Rows.Sorter.EXPERIENCE));
    }

    private void sort(MenuActionContext context) {
        Optional<Rows.Page.Sources> page = Rows.subject(context.context())
                .filter(Rows.Page.Sources.class::isInstance)
                .map(Rows.Page.Sources.class::cast);
        page.ifPresent(open ->
                openSources(context.player(), open.skill(), open.sorter().next()));
    }

    private List<Rows.LevelRow> levelRows(MenuContext context) {
        Optional<Skill> skill = Rows.skillOf(context);
        if (skill.isEmpty()) {
            return List.of();
        }
        Skill found = skill.get();
        int reached = views.of(context.viewer().getUniqueId(), found.id())
                .map(ViewProgress.SkillView::level)
                .orElse(LevelCurve.FIRST_LEVEL);
        List<Rows.LevelRow> rows = new ArrayList<>(found.curve().maximumLevel());
        for (int level = LevelCurve.FIRST_LEVEL; level <= found.curve().maximumLevel(); level++) {
            rows.add(new Rows.LevelRow(
                    level,
                    found.curve().costOf(level),
                    statsAt(found, level),
                    abilitiesAt(found, level),
                    level <= reached));
        }
        return List.copyOf(rows);
    }

    private String statsAt(Skill skill, int level) {
        StringBuilder written = new StringBuilder();
        for (Map.Entry<StatId, com.uxplima.skills.domain.LevelSeries> reward :
                skill.statPoints().entrySet()) {
            int points = (int) Numbers.asAmount(reward.getValue().valueAt(level));
            if (points <= 0) {
                continue;
            }
            if (written.length() > 0) {
                written.append(", ");
            }
            written.append(points).append(' ').append(reward.getKey().value());
        }
        return written.toString();
    }

    private String abilitiesAt(Skill skill, int level) {
        StringBuilder written = new StringBuilder();
        for (Ability ability : rules.catalogue().abilitiesOf(skill.id())) {
            if (ability.unlockLevel() != level) {
                continue;
            }
            if (written.length() > 0) {
                written.append(", ");
            }
            written.append(ability.display().name().fallback());
        }
        return written.toString();
    }

    private static List<Rows.SourceRow> sourceRows(MenuContext context) {
        return Rows.subject(context)
                .filter(Rows.Page.Sources.class::isInstance)
                .map(Rows.Page.Sources.class::cast)
                .map(Rows.Page.Sources::rows)
                .orElse(List.of());
    }

    private List<ViewProgress.AbilityView> abilityRows(MenuContext context) {
        return Rows.skillOf(context)
                .map(skill -> views.abilities(context.viewer().getUniqueId(), skill.id()))
                .orElse(List.of());
    }

    static String readable(String id) {
        String spaced = id.replace('-', ' ').replace('_', ' ').strip();
        return spaced.isEmpty() ? id : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private void registerValues(MenuBindings bindings) {
        bindings.placeholder("source", context -> ofSource(context, source -> readable(source.id())));
        bindings.placeholder(
                "source_icon",
                context -> ofSource(
                        context,
                        source -> source.match().keys().stream()
                                .map(org.bukkit.Material::matchMaterial)
                                .filter(java.util.Objects::nonNull)
                                .filter(org.bukkit.Material::isItem)
                                .findFirst()
                                .map(org.bukkit.Material::name)
                                .orElse("PAPER")));
        bindings.placeholder(
                "type",
                context -> ofSource(
                        context,
                        source -> text.word(
                                context.viewer(),
                                "source-type." + source.type().key(),
                                source.type().key())));
        bindings.placeholder(
                "experience_value",
                context -> ofSource(
                        context, source -> SkillText.rate(source.payout().experience())));
        bindings.placeholder(
                "chance",
                context -> ofSource(
                        context, source -> SkillText.rate(source.payout().chance() * 100.0d)));
        bindings.placeholder(
                "cooldown",
                context -> orNone(
                        context,
                        ofSource(
                                context,
                                source -> SkillText.time(source.payout().cooldown()))));
        bindings.placeholder(
                "sorter",
                context -> Rows.subject(context)
                        .filter(Rows.Page.Sources.class::isInstance)
                        .map(Rows.Page.Sources.class::cast)
                        .map(page -> text.word(context.viewer(), page.sorter().word()))
                        .orElse(""));
        registerLevelValues(bindings);
        registerAbilityValues(bindings);
    }

    private String orNone(MenuContext context, String value) {
        return value.isEmpty() ? text.word(context.viewer(), Keys.MENU_NONE) : value;
    }

    private void registerLevelValues(MenuBindings bindings) {
        registerLevelFacts(bindings);
        registerLevelState(bindings);
    }

    private void registerLevelFacts(MenuBindings bindings) {
        bindings.placeholder(
                "level_number",
                context -> Rows.levelRowOf(context)
                        .map(row -> String.valueOf(row.level()))
                        .orElse(""));
        bindings.placeholder(
                "level_cost",
                context -> Rows.levelRowOf(context)
                        .map(row -> SkillText.count(row.cost()))
                        .orElse(""));
        bindings.placeholder(
                "stats",
                context -> orNone(
                        context,
                        Rows.levelRowOf(context).map(Rows.LevelRow::stats).orElse("")));
        bindings.placeholder(
                "ability_opened",
                context -> orNone(
                        context,
                        Rows.levelRowOf(context).map(Rows.LevelRow::ability).orElse("")));
    }

    private void registerLevelState(MenuBindings bindings) {
        bindings.condition(
                "skills:level-reached",
                (context, arguments) ->
                        Rows.levelRowOf(context).map(Rows.LevelRow::reached).orElse(false));
        bindings.placeholder(
                "level_state",
                context -> Rows.levelRowOf(context)
                        .map(row -> text.word(
                                context.viewer(), row.reached() ? Keys.MENU_LEVEL_REACHED : Keys.MENU_LEVEL_AHEAD))
                        .orElse(""));
        bindings.placeholder(
                "level_icon",
                context -> Rows.levelRowOf(context)
                        .map(row -> RowLook.levelIcon(context, row.reached()))
                        .orElse(""));
        bindings.placeholder(
                "level_tone",
                context -> Rows.levelRowOf(context)
                        .map(row -> RowLook.levelTone(context, row.reached()))
                        .orElse(""));
    }

    private void registerAbilityValues(MenuBindings bindings) {
        registerAbilityFacts(bindings);
        registerAbilityState(bindings);
    }

    private void registerAbilityFacts(MenuBindings bindings) {
        bindings.placeholder(
                "ability",
                context -> ofAbility(
                        context,
                        view -> text.of(
                                context.viewer(), view.ability().display().name())));
        bindings.placeholder(
                "ability_description",
                context -> ofAbility(
                        context,
                        view -> text.of(
                                context.viewer(), view.ability().display().description())));
        bindings.placeholder("ability_icon", context -> ofAbility(context, view -> RowLook.abilityIcon(context, view)));
        bindings.placeholder("ability_level", context -> ofAbility(context, view -> String.valueOf(view.level())));
        bindings.placeholder(
                "ability_maximum",
                context ->
                        ofAbility(context, view -> String.valueOf(view.ability().maximumLevel())));
        bindings.placeholder("ability_value", context -> ofAbility(context, view -> SkillText.rate(view.value())));
        bindings.placeholder(
                "unlock",
                context ->
                        ofAbility(context, view -> String.valueOf(view.ability().unlockLevel())));
    }

    private void registerAbilityState(MenuBindings bindings) {
        bindings.condition(
                "skills:ability-open",
                (context, arguments) -> Rows.abilityRowOf(context)
                        .map(view -> view.unlocked() && !view.suppressed())
                        .orElse(false));
        bindings.condition(
                "skills:ability-locked",
                (context, arguments) ->
                        Rows.abilityRowOf(context).map(view -> !view.unlocked()).orElse(false));
        bindings.condition(
                "skills:ability-suppressed",
                (context, arguments) -> Rows.abilityRowOf(context)
                        .map(ViewProgress.AbilityView::suppressed)
                        .orElse(false));
        bindings.placeholder(
                "ability_state", context -> ofAbility(context, view -> text.word(context.viewer(), stateOf(view))));
        bindings.placeholder("ability_tone", context -> ofAbility(context, view -> RowLook.abilityTone(context, view)));
        bindings.placeholder("ability_glow", context -> ofAbility(context, RowLook::abilityGlow));
    }

    private static Keys stateOf(ViewProgress.AbilityView view) {
        if (!view.unlocked()) {
            return Keys.MENU_ABILITY_LOCKED;
        }
        return view.suppressed() ? Keys.MENU_ABILITY_SUPPRESSED : Keys.MENU_ABILITY_OPEN;
    }

    private static String ofSource(MenuContext context, Function<XpSource, String> of) {
        return Rows.sourceRowOf(context).map(Rows.SourceRow::source).map(of).orElse("");
    }

    private static String ofAbility(MenuContext context, Function<ViewProgress.AbilityView, String> of) {
        return Rows.abilityRowOf(context).map(of).orElse("");
    }
}
