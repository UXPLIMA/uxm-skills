package com.uxplima.skills.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.skills.adapter.outbound.SkillsBoardText;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.SkillCatalogue;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;
import org.junit.jupiter.api.Test;

class SkillBoardsTest {

    private static final UUID ALEX = UUID.randomUUID();
    private static final SkillId MINING = new SkillId("mining");

    private static final RulesSource NO_SKILLS = (RulesSource) Proxy.newProxyInstance(
            RulesSource.class.getClassLoader(), new Class<?>[] {RulesSource.class}, (proxy, method, args) -> {
                if (method.getName().equals("catalogue")) {
                    return SkillCatalogue.empty();
                }
                throw new UnsupportedOperationException(method.getName());
            });

    private static final Snapshot NOBODY = new Snapshot() {
        @Override
        public List<Ranked> top(int limit) {
            return List.of();
        }

        @Override
        public Map<Long, Integer> countByScore() {
            return Map.of();
        }

        @Override
        public OptionalLong scoreOf(UUID player) {
            return OptionalLong.empty();
        }
    };

    private final SkillBoards boards = new SkillBoards(NO_SKILLS, (kind, skill) -> NOBODY);

    @Test
    void theTotalAndTheAverageAreAlwaysThere() {
        assertThat(boards.boards()).extracting(Board::word).containsExactly("total", "average");
        assertThat(boards.skill(MINING).counts(BoardPeriod.ALLTIME))
                .as("all time is who is ahead now, not a count")
                .isFalse();
    }

    @Test
    void experienceCountsOnTheSkillAndLevelsOnTheTotalAndTheAverage() {
        List<String> added = new ArrayList<>();
        List<UUID> erased = new ArrayList<>();
        ExperienceBoards experience = new ExperienceBoards(
                boards, (player, board, amount) -> added.add(board.word() + "=" + amount), erased::add);

        experience.earned(ALEX, MINING, 120, 2);
        experience.earned(ALEX, MINING, 30, 0);
        experience.erase(ALEX);

        assertThat(added).containsExactly("mining=120", "total=2", "average=2", "mining=30");
        assertThat(erased).containsExactly(ALEX);
    }

    @Test
    void aScoreIsShownAsKeptWithNoSkillOnToDivideBy() {
        SkillsBoardText text = new SkillsBoardText((key, reader, values) -> key.name(), NO_SKILLS);

        assertThat(text.score(boards.average(), BoardPeriod.WEEKLY, 6, null)).isEqualTo("6");
        assertThat(text.score(boards.total(), BoardPeriod.ALLTIME, 9, null)).isEqualTo("9");
    }
}
