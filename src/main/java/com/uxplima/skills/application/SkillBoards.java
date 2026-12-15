package com.uxplima.skills.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.Snapshot;

public final class SkillBoards {

    public static final String TOTAL = "total";
    public static final String AVERAGE = "average";

    private record Made(SkillCatalogue catalogue, List<Board> boards) {}

    private final RulesSource rules;
    private final BiFunction<Leaderboard.Board, Optional<SkillId>, Snapshot> allTime;
    private volatile Made made;

    public SkillBoards(RulesSource rules, BiFunction<Leaderboard.Board, Optional<SkillId>, Snapshot> allTime) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.allTime = Objects.requireNonNull(allTime, "allTime");
        this.made = new Made(rules.catalogue(), make(rules.catalogue()));
    }

    public List<Board> boards() {
        SkillCatalogue now = rules.catalogue();
        Made last = made;
        if (last.catalogue() != now) {
            last = new Made(now, make(now));
            made = last;
        }
        return last.boards();
    }

    public Board skill(SkillId skill) {
        return Board.counter(Objects.requireNonNull(skill, "skill").value())
                .withAllTime(allTime.apply(Leaderboard.Board.SKILL, Optional.of(skill)));
    }

    public Board total() {
        return Board.counter(TOTAL).withAllTime(allTime.apply(Leaderboard.Board.TOTAL, Optional.empty()));
    }

    public Board average() {
        return Board.counter(AVERAGE).withAllTime(allTime.apply(Leaderboard.Board.AVERAGE, Optional.empty()));
    }

    public static boolean isAverage(Board board) {
        return board.word().equals(AVERAGE);
    }

    private List<Board> make(SkillCatalogue catalogue) {
        List<Board> boards = new ArrayList<>();
        for (Skill skill : catalogue.enabledSkills()) {
            String word = skill.id().value();
            if (!word.equals(TOTAL) && !word.equals(AVERAGE)) {
                boards.add(skill(skill.id()));
            }
        }
        boards.add(total());
        boards.add(average());
        return List.copyOf(boards);
    }
}
