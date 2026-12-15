package com.uxplima.skills.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.domain.Skill;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class LeaderboardMenu {

    public static final String MENU = "top";

    public static final int ROWS = 6;

    private final Windows windows;
    private final Leaderboard leaderboard;
    private final int depth;

    public LeaderboardMenu(MenuBindings bindings, Windows windows, Leaderboard leaderboard, int depth) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        if (depth < 1) {
            throw new IllegalArgumentException("a board holds at least one place, got: " + depth);
        }
        this.depth = depth;

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("skills:standings", LeaderboardMenu::rows);
        bindings.condition("skills:nobody", LeaderboardMenu::nobody);
        registerValues(bindings);
    }

    public void openSkill(Player player, Skill skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        List<Leaderboard.Standing> standings = leaderboard.top(Leaderboard.Board.SKILL, Optional.of(skill.id()), depth);
        windows.open(player, MENU, new Rows.Page.Top(Optional.of(skill), Leaderboard.Board.SKILL, standings));
    }

    public void openTotal(Player player) {
        Objects.requireNonNull(player, "player");
        List<Leaderboard.Standing> standings = leaderboard.top(Leaderboard.Board.TOTAL, Optional.empty(), depth);
        windows.open(player, MENU, new Rows.Page.Top(Optional.empty(), Leaderboard.Board.TOTAL, standings));
    }

    public void openAverage(Player player) {
        Objects.requireNonNull(player, "player");
        List<Leaderboard.Standing> standings = leaderboard.top(Leaderboard.Board.AVERAGE, Optional.empty(), depth);
        windows.open(player, MENU, new Rows.Page.Top(Optional.empty(), Leaderboard.Board.AVERAGE, standings));
    }

    private static List<Leaderboard.Standing> rows(MenuContext context) {
        return page(context).map(Rows.Page.Top::rows).orElse(List.of());
    }

    private static boolean nobody(MenuContext context, Map<String, String> arguments) {
        return rows(context).isEmpty();
    }

    private static Optional<Rows.Page.Top> page(MenuContext context) {
        return Rows.subject(context).filter(Rows.Page.Top.class::isInstance).map(Rows.Page.Top.class::cast);
    }

    private void registerValues(MenuBindings bindings) {
        bindings.placeholder("player", context -> ofStanding(context, Leaderboard.Standing::name));
        bindings.placeholder(
                "player_id",
                context -> ofStanding(context, standing -> standing.player().toString()));
        bindings.placeholder(
                "position", context -> ofStanding(context, standing -> String.valueOf(standing.position())));
        bindings.placeholder("top_level", context -> ofStanding(context, standing -> String.valueOf(standing.level())));
        bindings.placeholder(
                "top_experience", context -> ofStanding(context, standing -> SkillText.count(standing.experience())));
        bindings.placeholder(
                "board",
                context -> page(context)
                        .map(top -> top.board().name().toLowerCase(java.util.Locale.ROOT))
                        .orElse(""));
    }

    private static String ofStanding(MenuContext context, Function<Leaderboard.Standing, String> of) {
        return Rows.standingOf(context).map(of).orElse("");
    }
}
