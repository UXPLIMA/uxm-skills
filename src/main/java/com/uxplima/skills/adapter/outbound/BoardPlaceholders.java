package com.uxplima.skills.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.OfflinePlayer;

import com.uxplima.skills.application.SkillBoards;
import com.uxplima.skills.application.ViewProgress;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Leaderboard;
import org.jspecify.annotations.Nullable;

public final class BoardPlaceholders {

    private static final String VALUE_PREFIX = "value_";
    private static final String ALL_TIME_SUFFIX = "_" + BoardPeriod.ALLTIME.word();

    private final BoardAnswers answers;
    private final Leaderboard leaderboard;
    private final ViewProgress views;
    private final RulesSource rules;

    public BoardPlaceholders(BoardAnswers answers, Leaderboard leaderboard, ViewProgress views, RulesSource rules) {
        this.answers = Objects.requireNonNull(answers, "answers");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        this.views = Objects.requireNonNull(views, "views");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public boolean isBoardKey(String key) {
        return answers.handles(key);
    }

    public @Nullable String answer(@Nullable OfflinePlayer reader, String key) {
        if (reader != null && key.startsWith(VALUE_PREFIX) && key.endsWith(ALL_TIME_SUFFIX)) {
            String word = key.substring(VALUE_PREFIX.length(), key.length() - ALL_TIME_SUFFIX.length());
            var board = leaderboard.board(word).filter(found -> leaderboard.runs(found, BoardPeriod.ALLTIME));
            if (board.isPresent()) {
                return String.valueOf(ownLevel(reader.getUniqueId(), word));
            }
        }
        return reader == null
                ? answers.answer(null, null, key)
                : answers.answer(reader.getUniqueId(), reader.getName(), key);
    }

    private long ownLevel(UUID player, String word) {
        if (word.equals(SkillBoards.TOTAL) || word.equals(SkillBoards.AVERAGE)) {
            long total = views.totalLevel(player);
            int skills = rules.catalogue().enabledCount();
            return word.equals(SkillBoards.AVERAGE) && skills > 0 ? total / skills : total;
        }
        return views.of(player, new SkillId(word))
                .map(ViewProgress.SkillView::level)
                .orElse(0);
    }
}
