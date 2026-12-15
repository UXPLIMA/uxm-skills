package com.uxplima.skills.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.Trait;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class StatsMenu {

    public static final String MENU = "stats";

    public static final int ROWS = 5;

    private final Windows windows;
    private final ViewProgress views;
    private final SkillText text;

    public StatsMenu(MenuBindings bindings, Windows windows, ViewProgress views, SkillText text) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.views = Objects.requireNonNull(views, "views");
        this.text = Objects.requireNonNull(text, "text");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:stats", this::rows);
        bindings.action("skills:stats", context -> open(context.player()));
        registerValues(bindings);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        windows.open(player, MENU, new Rows.Page.Stats());
    }

    private List<ViewProgress.StatView> rows(MenuContext context) {
        return views.stats(context.viewer().getUniqueId());
    }

    private void registerValues(MenuBindings bindings) {
        bindings.placeholder(
                "stat",
                context -> ofStat(
                        context,
                        view -> text.of(context.viewer(), view.stat().display().name())));
        bindings.placeholder(
                "stat_description",
                context -> ofStat(
                        context,
                        view -> text.of(context.viewer(), view.stat().display().description())));
        bindings.placeholder(
                "stat_id", context -> ofStat(context, view -> view.stat().id().value()));
        bindings.placeholder(
                "stat_icon",
                context -> ofStat(context, view -> view.stat().display().icon()));
        bindings.placeholder(
                "stat_colour",
                context -> ofStat(context, view -> view.stat().display().colour()));
        bindings.placeholder("stat_value", context -> ofStat(context, view -> SkillText.rate(view.value())));
        bindings.placeholder("stat_points", context -> ofStat(context, view -> String.valueOf(view.points())));
        bindings.placeholder("stat_from", context -> ofStat(context, StatsMenu::whereFrom));
        bindings.placeholder("stat_traits", context -> ofStat(context, view -> traits(context, view)));
        bindings.placeholder("stat_base", context -> ofStat(context, view -> SkillText.rate(view.base())));
        bindings.placeholder("stat_modifiers", context -> orNone(context, ofStat(context, StatsMenu::modifiers)));
    }

    private String orNone(MenuContext context, String value) {
        return value.isEmpty() ? text.word(context.viewer(), Keys.MENU_NONE) : value;
    }

    private static String whereFrom(ViewProgress.StatView view) {
        StringBuilder written = new StringBuilder();
        for (Map.Entry<SkillId, Integer> entry : view.from().entrySet()) {
            if (written.length() > 0) {
                written.append(", ");
            }
            written.append(entry.getKey().value()).append(' ').append(entry.getValue());
        }
        return written.toString();
    }

    private String traits(MenuContext context, ViewProgress.StatView view) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<Trait, Double> entry : view.traits().entrySet()) {
            String key = entry.getKey().key();
            lines.add(text.word(context.viewer(), "trait." + key, key) + " " + SkillText.rate(entry.getValue()));
        }
        return String.join(", ", lines);
    }

    private static String modifiers(ViewProgress.StatView view) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Double> entry : view.modifiers().entrySet()) {
            lines.add(entry.getKey() + " " + SkillText.rate(entry.getValue()));
        }
        return String.join(", ", lines);
    }

    private static String ofStat(MenuContext context, Function<ViewProgress.StatView, String> of) {
        return Rows.statRowOf(context).map(of).orElse("");
    }
}
