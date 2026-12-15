package com.uxplima.skills.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.domain.Skill;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class MainMenu {

    public static final String MENU = "main";

    public static final int ROWS = 5;

    private final Windows windows;
    private final ViewProgress views;
    private final SkillText text;
    private final SkillScreens screens;
    private final LeaderboardMenu leaderboard;

    public MainMenu(
            MenuBindings bindings,
            Windows windows,
            ViewProgress views,
            SkillText text,
            SkillScreens screens,
            LeaderboardMenu leaderboard) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.views = Objects.requireNonNull(views, "views");
        this.text = Objects.requireNonNull(text, "text");
        this.screens = Objects.requireNonNull(screens, "screens");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:skills", this::rows);
        bindings.action("skills:open", this::openSkill);
        bindings.action("skills:top", this::openTop);
        registerValues(bindings);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        windows.open(player, MENU, null);
    }

    private List<Rows.SkillRow> rows(MenuContext context) {
        List<Rows.SkillRow> rows = new ArrayList<>();
        for (ViewProgress.SkillView view : views.all(context.viewer().getUniqueId())) {
            rows.add(new Rows.SkillRow(rows.size(), view));
        }
        return List.copyOf(rows);
    }

    private void openSkill(MenuActionContext context) {
        Rows.skillOf(context.context()).ifPresent(skill -> screens.openSkill(context.player(), skill));
    }

    private void openTop(MenuActionContext context) {
        Rows.skillOf(context.context())
                .ifPresentOrElse(
                        skill -> leaderboard.openSkill(context.player(), skill),
                        () -> leaderboard.openTotal(context.player()));
    }

    private void registerValues(MenuBindings bindings) {
        bindings.placeholder(
                "skill",
                context -> ofSkill(
                        context,
                        skill -> text.of(context.viewer(), skill.display().name())));
        bindings.placeholder(
                "skill_id", context -> ofSkill(context, skill -> skill.id().value()));
        bindings.placeholder(
                "skill_icon",
                context -> ofSkill(context, skill -> skill.display().icon()));
        bindings.placeholder(
                "skill_colour",
                context -> ofSkill(context, skill -> skill.display().colour()));
        bindings.placeholder(
                "skill_description",
                context -> ofSkill(
                        context,
                        skill -> text.of(context.viewer(), skill.display().description())));
        bindings.placeholder(
                "maximum",
                context ->
                        ofSkill(context, skill -> String.valueOf(skill.curve().maximumLevel())));
        bindings.placeholder(
                "badge",
                context -> ofSkill(
                        context,
                        skill -> text.of(context.viewer(), skill.capstone().badge())));
        bindings.placeholder(
                "skill_position",
                context -> Rows.skillRowOf(context)
                        .map(row -> String.valueOf(row.index()))
                        .orElse(""));
        registerNumbers(bindings);
    }

    private void registerNumbers(MenuBindings bindings) {
        bindings.placeholder("skill_level", context -> ofView(context, view -> String.valueOf(view.level())));
        bindings.placeholder("experience", context -> ofView(context, view -> SkillText.count(view.experience())));
        bindings.placeholder("into", context -> ofView(context, view -> SkillText.count(view.into())));
        bindings.placeholder("next", context -> ofView(context, view -> SkillText.count(view.toNext())));
        bindings.placeholder("cost", context -> ofView(context, view -> SkillText.count(view.cost())));
        bindings.placeholder("percent", context -> ofView(context, view -> SkillText.rate(view.percent())));
        bindings.placeholder("multiplier", context -> ofView(context, view -> SkillText.rate(view.multiplier())));
        bindings.condition(
                "skills:finished",
                (context, arguments) ->
                        viewOf(context).map(ViewProgress.SkillView::finished).orElse(false));
        bindings.condition(
                "skills:unfinished",
                (context, arguments) ->
                        viewOf(context).map(view -> !view.finished()).orElse(true));
    }

    private static String ofSkill(MenuContext context, Function<Skill, String> of) {
        return Rows.skillOf(context).map(of).orElse("");
    }

    private String ofView(MenuContext context, Function<ViewProgress.SkillView, String> of) {
        return viewOf(context).map(of).orElse("");
    }

    private Optional<ViewProgress.SkillView> viewOf(MenuContext context) {
        Optional<Rows.SkillRow> row = Rows.skillRowOf(context);
        if (row.isPresent()) {
            return row.map(Rows.SkillRow::view);
        }
        return Rows.subject(context)
                .flatMap(Rows.Page::about)
                .flatMap(skill -> views.of(context.viewer().getUniqueId(), skill.id()));
    }
}
