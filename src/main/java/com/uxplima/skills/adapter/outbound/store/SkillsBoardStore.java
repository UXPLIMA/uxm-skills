package com.uxplima.skills.adapter.outbound.store;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardStore;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.SqlBoardStore;
import com.uxplima.uxmlib.storage.sql.Database;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class SkillsBoardStore implements BoardStore {

    private final SqlBoardStore shared;
    private final Database database;
    private final Logger logger;
    private final String selectTopSql;
    private final String countByScoreSql;

    public SkillsBoardStore(Database database, Tables tables, java.util.logging.Logger sharedLogger, Logger logger) {
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.shared = new SqlBoardStore(database, tables.board(), tables.names(), sharedLogger);
        String shown = " FROM " + tables.board() + " b LEFT JOIN " + tables.names() + " n ON n.player = b.player_id"
                + " WHERE b.board_name = ? AND b.board_period = ? AND b.window_start = ? AND b.score > 0"
                + " AND (n.hidden IS NULL OR n.hidden = 0)";
        this.selectTopSql = "SELECT b.player_id, b.score, n.name AS player_name" + shown
                + " ORDER BY b.score DESC, b.reached_at ASC, b.player_id ASC LIMIT ?";
        this.countByScoreSql = "SELECT b.score AS score, COUNT(*) AS players" + shown + " GROUP BY b.score";
    }

    @Override
    public void add(UUID player, Board board, Map<BoardPeriod, Long> windows, long amount, long at) {
        shared.add(player, board, windows, amount, at);
    }

    @Override
    public List<Ranked> top(Board board, BoardPeriod period, long window, int limit) {
        try {
            return database.transaction(sql -> sql.query(
                    selectTopSql,
                    statement -> {
                        statement.setString(1, board.word());
                        statement.setString(2, period.word());
                        statement.setLong(3, window);
                        statement.setInt(4, limit);
                    },
                    row -> new Ranked(
                            UUID.fromString(row.getString("player_id")),
                            blankToNull(row.getString("player_name")),
                            row.getLong("score"))));
        } catch (RuntimeException unreadable) {
            logger.error("Cannot read the board {} {}", board.word(), period.word(), unreadable);
            return List.of();
        }
    }

    @Override
    public Map<Long, Integer> countByScore(Board board, BoardPeriod period, long window) {
        try {
            List<long[]> rows = database.transaction(sql -> sql.query(
                    countByScoreSql,
                    statement -> {
                        statement.setString(1, board.word());
                        statement.setString(2, period.word());
                        statement.setLong(3, window);
                    },
                    row -> new long[] {row.getLong("score"), row.getLong("players")}));
            Map<Long, Integer> players = new HashMap<>();
            rows.forEach(row -> players.put(row[0], (int) row[1]));
            return Map.copyOf(players);
        } catch (RuntimeException unreadable) {
            logger.error("Cannot count the board {} {}", board.word(), period.word(), unreadable);
            return Map.of();
        }
    }

    @Override
    public Map<Slot, Long> scoresOf(UUID player, Map<BoardPeriod, Long> windows) {
        return shared.scoresOf(player, windows);
    }

    @Override
    public void forgetBefore(BoardPeriod period, long window) {
        shared.forgetBefore(period, window);
    }

    @Override
    public void erase(UUID player) {
        shared.erase(player);
    }

    @Override
    public void name(UUID player, String name) {}

    private static @Nullable String blankToNull(@Nullable String name) {
        return name == null || name.isBlank() ? null : name;
    }
}
