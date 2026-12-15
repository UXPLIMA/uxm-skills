package com.uxplima.skills.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.skills.application.ViewAntiFarm;
import com.uxplima.skills.application.message.TermKeys;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class AntiFarmMenu {

    public static final String MENU = "antifarm";

    public static final int ROWS = 4;

    private final Windows windows;
    private final ViewAntiFarm rates;

    public AntiFarmMenu(MenuBindings bindings, Windows windows, ViewAntiFarm rates, Messages messages) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.rates = Objects.requireNonNull(rates, "rates");
        Objects.requireNonNull(messages, "messages");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:terms", AntiFarmMenu::rows);
        bindings.action("skills:antifarm", context -> open(context.player()));
        bindings.condition("skills:full-rate", (context, arguments) -> total(context) >= 1.0d);
        bindings.placeholder("rate", context -> SkillText.rate(total(context) * 100.0d));
        bindings.placeholder(
                "term",
                context -> Rows.termRowOf(context).map(row -> row.term().key()).orElse(""));
        bindings.placeholder(
                "factor",
                context -> Rows.termRowOf(context)
                        .map(row -> SkillText.rate(row.factor()))
                        .orElse(""));
        bindings.placeholder(
                "why",
                context -> Rows.termRowOf(context)
                        .map(row -> Text.plain(messages.render(context.viewer(), TermKeys.of(row.term()))))
                        .orElse(""));
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        ViewAntiFarm.Rate rate = rates.of(player.getUniqueId());
        List<Rows.TermRow> rows = new ArrayList<>();
        rate.factors().forEach((term, factor) -> rows.add(new Rows.TermRow(term, factor)));
        windows.open(player, MENU, new Rows.Page.Rate(rows, rate.total()));
    }

    private static List<Rows.TermRow> rows(MenuContext context) {
        return page(context).map(Rows.Page.Rate::rows).orElse(List.of());
    }

    private static double total(MenuContext context) {
        return page(context).map(Rows.Page.Rate::total).orElse(1.0d);
    }

    private static Optional<Rows.Page.Rate> page(MenuContext context) {
        return Rows.subject(context).filter(Rows.Page.Rate.class::isInstance).map(Rows.Page.Rate.class::cast);
    }

    public static boolean hasAnything(Map<?, ?> factors) {
        return !factors.isEmpty();
    }
}
