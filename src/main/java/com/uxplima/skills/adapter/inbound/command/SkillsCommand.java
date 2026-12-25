package com.uxplima.skills.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.skills.adapter.inbound.gui.AntiFarmMenu;
import com.uxplima.skills.adapter.inbound.gui.LeaderboardMenu;
import com.uxplima.skills.adapter.inbound.gui.MainMenu;
import com.uxplima.skills.adapter.inbound.gui.Rows;
import com.uxplima.skills.adapter.inbound.gui.SkillScreens;
import com.uxplima.skills.adapter.inbound.gui.StatsMenu;
import com.uxplima.skills.application.SkillBoards;
import com.uxplima.skills.application.SpendAbilityPoints;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.port.Choices;
import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = SkillsCommand.KEY, fallbackName = "skills", description = "Open your skills")
public final class SkillsCommand {

    public static final String KEY = "skills";

    private static final String USE = "uxmskills.use";
    private static final String TOP = "uxmskills.top";

    private final RulesSource rules;
    private final Leaderboard leaderboard;
    private final com.uxplima.uxmlib.board.Leaderboard periods;

    private final int places;

    private static final String AVERAGE = "average";

    private final LeaderboardMenu board;
    private final MainMenu menu;
    private final SkillScreens screens;
    private final StatsMenu stats;
    private final AntiFarmMenu rate;
    private final Choices choices;
    private final SpendAbilityPoints spending;
    private final Messages messages;

    public SkillsCommand(
            RulesSource rules,
            Leaderboard leaderboard,
            com.uxplima.uxmlib.board.Leaderboard periods,
            int places,
            LeaderboardMenu board,
            MainMenu menu,
            SkillScreens screens,
            StatsMenu stats,
            AntiFarmMenu rate,
            Choices choices,
            SpendAbilityPoints spending,
            Messages messages) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        this.periods = Objects.requireNonNull(periods, "periods");
        if (places < 1) {
            throw new IllegalArgumentException("a board holds at least one place, got: " + places);
        }
        this.places = places;
        this.board = Objects.requireNonNull(board, "board");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.screens = Objects.requireNonNull(screens, "screens");
        this.stats = Objects.requireNonNull(stats, "stats");
        this.rate = Objects.requireNonNull(rate, "rate");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.spending = Objects.requireNonNull(spending, "spending");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Permission(USE)
    @Subcommand("")
    @PlayerOnly
    public void open(Sender sender) {
        withPlayer(sender, menu::open);
    }

    @Permission(USE)
    @FromConfig(value = "skill", fallbackName = "skill", description = "Open a skill")
    @PlayerOnly
    public void skill(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, screens::openSkill);
    }

    @Permission(USE)
    @FromConfig(value = "levels", fallbackName = "levels", description = "See the reward of every level")
    @PlayerOnly
    public void levels(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, screens::openLevels);
    }

    @Permission(USE)
    @FromConfig(value = "sources", fallbackName = "sources", description = "See how to earn experience in a skill")
    @PlayerOnly
    public void sources(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, (player, found) -> screens.openSources(player, found, Rows.Sorter.EXPERIENCE));
    }

    @Permission(USE)
    @FromConfig(value = "abilities", fallbackName = "abilities", description = "See what a skill unlocks")
    @PlayerOnly
    public void abilities(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, screens::openAbilities);
    }

    @Permission(USE)
    @FromConfig(value = "stats", fallbackName = "stats", description = "See your stats")
    @PlayerOnly
    public void stats(Sender sender) {
        withPlayer(sender, stats::open);
    }

    @Permission(USE)
    @FromConfig(value = "rate", fallbackName = "rate", description = "See how your experience rate is worked out")
    @PlayerOnly
    public void rate(Sender sender) {
        withPlayer(sender, rate::open);
    }

    @Permission(TOP)
    @FromConfig(value = "top", fallbackName = "top", description = "See the best players of a skill")
    public void top(
            Sender sender,
            @Arg("board") @SuggestUsing(BoardSuggestions.BOARD) String board,
            @Arg(value = "period", optional = true, def = "alltime") @SuggestUsing(BoardSuggestions.PERIOD)
                    String period) {
        CommandSender who = sender.bukkit();
        String word = board.toLowerCase(Locale.ROOT);
        Optional<BoardPeriod> when = BoardPeriod.byWord(period.toLowerCase(Locale.ROOT));
        Optional<Skill> found = skillOf(word);
        boolean summed = word.equals(SkillBoards.TOTAL) || word.equals(AVERAGE);
        if (when.isEmpty() || (found.isEmpty() && !summed)) {
            messages.send(who, Keys.TOP_UNKNOWN, Text.placeholder("board", board), Text.placeholder("period", period));
            return;
        }
        if (when.get() == BoardPeriod.ALLTIME && found.isPresent()) {
            printBoard(who, found.get());
            return;
        }
        if (when.get() == BoardPeriod.ALLTIME) {
            printSummed(who, word.equals(AVERAGE));
            return;
        }
        printPeriod(who, word, found, when.get());
    }

    private void printSummed(CommandSender who, boolean average) {
        List<Leaderboard.Standing> standings = leaderboard.top(
                average ? Leaderboard.Board.AVERAGE : Leaderboard.Board.TOTAL, Optional.empty(), places);
        messages.send(
                who,
                Keys.TOP_HEADER,
                Text.component("skill", messages.render(who, average ? Keys.BOARD_AVERAGE : Keys.BOARD_TOTAL)));
        if (standings.isEmpty()) {
            messages.send(who, Keys.TOP_EMPTY);
            return;
        }
        for (Leaderboard.Standing standing : standings) {
            messages.send(
                    who,
                    Keys.TOP_ENTRY,
                    Text.placeholder("position", String.valueOf(standing.position())),
                    Text.placeholder("player", standing.name()),
                    Text.placeholder("skill_level", String.valueOf(standing.level())),
                    Text.placeholder("experience", String.valueOf(standing.experience())));
        }
    }

    private void printPeriod(CommandSender who, String word, Optional<Skill> skill, BoardPeriod period) {
        Optional<com.uxplima.uxmlib.board.Board> board =
                periods.board(skill.map(found -> found.id().value()).orElse(word));
        int divisor = word.equals(AVERAGE) ? Math.max(1, rules.catalogue().enabledCount()) : 1;
        List<com.uxplima.uxmlib.board.Leaderboard.Row> rows = IntStream.rangeClosed(1, places)
                .mapToObj(place -> board.flatMap(found -> periods.at(found, period, place)))
                .flatMap(Optional::stream)
                .toList();
        Component boardName = skill.<Component>map(
                        found -> Component.text(found.display().name().in(messages.localeOf(who))))
                .orElseGet(() -> messages.render(who, word.equals(AVERAGE) ? Keys.BOARD_AVERAGE : Keys.BOARD_TOTAL));
        messages.send(
                who,
                Keys.TOP_PERIOD_HEADER,
                Text.component("board", boardName),
                Text.component("period", messages.render(who, periodName(period))));
        if (rows.isEmpty()) {
            messages.send(who, Keys.TOP_EMPTY);
            return;
        }
        for (int place = 0; place < rows.size(); place++) {
            com.uxplima.uxmlib.board.Leaderboard.Row row = rows.get(place);
            messages.send(
                    who,
                    Keys.TOP_PERIOD_LINE,
                    Text.placeholder("position", String.valueOf(place + 1)),
                    Text.placeholder("player", row.name()),
                    Text.placeholder("score", String.valueOf(row.score() / divisor)));
        }
    }

    private static Keys periodName(BoardPeriod period) {
        return switch (period) {
            case ALLTIME -> Keys.PERIOD_ALLTIME;
            case MONTHLY -> Keys.PERIOD_MONTHLY;
            case WEEKLY -> Keys.PERIOD_WEEKLY;
            case DAILY -> Keys.PERIOD_DAILY;
        };
    }

    @Permission(TOP)
    @FromConfig(value = "total", fallbackName = "total", description = "See the best players by total level")
    @PlayerOnly
    public void total(Sender sender) {
        withPlayer(sender, board::openTotal);
    }

    @Permission(TOP)
    @FromConfig(value = "average", fallbackName = "average", description = "See the best players by average level")
    @PlayerOnly
    public void average(Sender sender) {
        withPlayer(sender, board::openAverage);
    }

    @Permission(USE)
    @FromConfig(value = "choose", fallbackName = "choose", description = "Choose a skill to train")
    @PlayerOnly
    public void choose(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, (player, found) -> {
            String name = found.display().name().in(messages.localeOf(player));
            if (!choices.choose(player.getUniqueId(), found.id(), limitFor(player))) {
                messages.send(
                        player,
                        Keys.SKILL_CHOICE_FULL,
                        Text.placeholder(
                                "chosen",
                                String.valueOf(
                                        choices.chosen(player.getUniqueId()).size())));
                return;
            }
            messages.send(player, Keys.SKILL_CHOSEN, Text.placeholder("skill", name));
        });
    }

    @Permission(USE)
    @FromConfig(value = "buy", fallbackName = "buy", description = "Spend a skill point on an ability")
    @PlayerOnly
    public void buy(Sender sender, @Arg("ability") String ability) {
        withPlayer(sender, player -> buyOne(player, ability));
    }

    private void buyOne(Player player, String ability) {
        if (!spending.enabled()) {
            messages.send(player, Keys.POINTS_DISABLED);
            return;
        }
        SpendAbilityPoints.Result result = spending.buy(player.getUniqueId(), AbilityId.of(ability));
        if (result instanceof SpendAbilityPoints.Result.Bought bought) {
            messages.send(
                    player,
                    Keys.POINTS_BOUGHT,
                    Text.placeholder(
                            "ability", bought.ability().display().name().in(messages.localeOf(player))),
                    Text.placeholder("now", String.valueOf(bought.level())),
                    Text.placeholder("left", String.valueOf(bought.after().available())));
            return;
        }
        SpendAbilityPoints.Result.Refused refused = (SpendAbilityPoints.Result.Refused) result;
        messages.send(
                player,
                switch (refused.reason()) {
                    case DISABLED -> Keys.POINTS_DISABLED;
                    case UNKNOWN -> Keys.POINTS_UNKNOWN_ABILITY;
                    case LOCKED -> Keys.POINTS_LOCKED;
                    case AT_MAXIMUM -> Keys.POINTS_AT_MAXIMUM;
                    case TOO_EXPENSIVE -> Keys.POINTS_TOO_EXPENSIVE;
                },
                Text.placeholder("ability", ability),
                Text.placeholder("cost", String.valueOf(refused.cost())),
                Text.placeholder("left", String.valueOf(refused.budget().available())));
    }

    @Permission(USE)
    @FromConfig(value = "refund", fallbackName = "refund", description = "Take your points back from a skill")
    @PlayerOnly
    public void refund(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, (player, found) -> {
            if (!spending.enabled()) {
                messages.send(player, Keys.POINTS_DISABLED);
                return;
            }
            int back = spending.refund(player.getUniqueId(), found.id());
            messages.send(
                    player,
                    back > 0 ? Keys.POINTS_REFUNDED : Keys.POINTS_NOTHING_TO_REFUND,
                    Text.placeholder("skill", found.display().name().in(messages.localeOf(player))),
                    Text.placeholder("points", String.valueOf(back)));
        });
    }

    @Permission(USE)
    @FromConfig(value = "forget", fallbackName = "forget", description = "Stop training a skill")
    @PlayerOnly
    public void forget(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withSkill(sender, skill, (player, found) -> {
            choices.forget(player.getUniqueId(), found.id());
            messages.send(
                    player,
                    Keys.SKILL_NOT_EARNING,
                    Text.placeholder("skill", found.display().name().in(messages.localeOf(player))));
        });
    }

    private int limitFor(Player player) {
        int limit = rules.specialisationDefault();
        for (java.util.Map.Entry<String, Integer> node :
                rules.specialisationNodes().entrySet()) {
            if (player.hasPermission(node.getKey())) {
                limit = Math.max(limit, node.getValue());
            }
        }
        return limit;
    }

    @Permission(USE)
    @FromConfig(value = "rank", fallbackName = "rank", description = "See your rank")
    @PlayerOnly
    public void rank(Sender sender, @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        withPlayer(sender, player -> rankOf(player, skill));
    }

    private void rankOf(Player player, String skill) {
        Optional<Skill> found = skillOf(skill);
        if (found.isEmpty()) {
            messages.send(player, Keys.UNKNOWN_SKILL, Text.placeholder("input", skill));
            return;
        }
        String name = found.get().display().name().in(messages.localeOf(player));
        OptionalInt position = leaderboard.positionOf(
                player.getUniqueId(),
                Leaderboard.Board.SKILL,
                Optional.of(found.get().id()));
        if (position.isEmpty()) {
            messages.send(player, Keys.RANK_UNRANKED, Text.placeholder("skill", name));
            return;
        }
        messages.send(
                player,
                Keys.RANK,
                Text.placeholder("skill", name),
                Text.placeholder("position", String.valueOf(position.getAsInt())));
    }

    void printBoard(CommandSender who, Skill skill) {
        List<Leaderboard.Standing> standings =
                leaderboard.top(Leaderboard.Board.SKILL, Optional.of(skill.id()), places);
        String name = skill.display().name().in(messages.localeOf(who));
        messages.send(who, Keys.TOP_HEADER, Text.placeholder("skill", name));
        if (standings.isEmpty()) {
            messages.send(who, Keys.TOP_EMPTY);
            return;
        }
        for (Leaderboard.Standing standing : standings) {
            messages.send(
                    who,
                    Keys.TOP_ENTRY,
                    Text.placeholder("position", String.valueOf(standing.position())),
                    Text.placeholder("player", standing.name()),
                    Text.placeholder("skill_level", String.valueOf(standing.level())),
                    Text.placeholder("experience", String.valueOf(standing.experience())));
        }
    }

    @FunctionalInterface
    private interface OnSkill {
        void run(Player player, Skill skill);
    }

    private void withSkill(Sender sender, String written, OnSkill then) {
        withPlayer(sender, player -> {
            Optional<Skill> found = skillOf(written);
            if (found.isEmpty()) {
                messages.send(player, Keys.UNKNOWN_SKILL, Text.placeholder("input", written));
                return;
            }
            then.run(player, found.get());
        });
    }

    private void withPlayer(Sender sender, java.util.function.Consumer<Player> then) {
        sender.player().ifPresent(then);
    }

    private Optional<Skill> skillOf(String written) {
        try {
            return rules.catalogue().skill(SkillId.of(written)).filter(Skill::enabled);
        } catch (IllegalArgumentException notAName) {
            return Optional.empty();
        }
    }

    public List<String> skillNames() {
        return rules.catalogue().enabledSkills().stream()
                .map(skill -> skill.id().value())
                .toList();
    }
}
