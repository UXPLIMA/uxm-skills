package com.uxplima.skills.adapter.outbound.store;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sql.Database;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class CachedLeaderboard implements Leaderboard, AutoCloseable {

    private record Snapshot(List<Standing> standings, Map<UUID, Integer> positions) {}

    private record Key(Board board, String skill) {}

    private final Database database;
    private final Tables tables;
    private final RulesSource rules;
    private final Logger logger;
    private final int size;
    private final TaskHandle task;

    private final String perSkill;
    private final String totals;

    private volatile Map<Key, Snapshot> snapshots = Map.of();

    public CachedLeaderboard(
            Database database,
            Tables tables,
            RulesSource rules,
            Scheduler scheduler,
            Logger logger,
            int size,
            Duration refresh) {
        this.database = Objects.requireNonNull(database, "database");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(refresh, "refresh");
        if (size < 1) {
            throw new IllegalArgumentException("a leaderboard holds at least one place, got: " + size);
        }
        this.size = size;
        this.perSkill = "SELECT p.player AS player, p.experience AS experience, p.level AS level,"
                + " n.name AS name FROM " + tables.progress() + " p LEFT JOIN " + tables.names()
                + " n ON n.player = p.player WHERE p.skill = ? AND p.experience > 0"
                + " AND (n.hidden IS NULL OR n.hidden = 0)"
                + " ORDER BY p.experience DESC, p.player ASC LIMIT ?";
        this.totals = "SELECT p.player AS player, SUM(p.experience) AS experience, SUM(p.level) AS level,"
                + " MAX(n.name) AS name FROM " + tables.progress() + " p LEFT JOIN " + tables.names()
                + " n ON n.player = p.player WHERE (n.hidden IS NULL OR n.hidden = 0)"
                + " GROUP BY p.player HAVING SUM(p.experience) > 0"
                + " ORDER BY SUM(p.level) DESC, p.player ASC LIMIT ?";
        this.task = scheduler.asyncTimer(Duration.ZERO, refresh, handle -> refresh());
    }

    @Override
    public List<Standing> top(Board board, Optional<SkillId> skill, int limit) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(skill, "skill");
        if (limit < 1) {
            throw new IllegalArgumentException("a limit is at least 1, got: " + limit);
        }
        Snapshot snapshot = snapshots.get(keyOf(board, skill));
        if (snapshot == null) {
            return List.of();
        }
        List<Standing> standings = snapshot.standings();
        return standings.size() <= limit ? standings : List.copyOf(standings.subList(0, limit));
    }

    @Override
    public OptionalInt positionOf(UUID player, Board board, Optional<SkillId> skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(skill, "skill");
        Snapshot snapshot = snapshots.get(keyOf(board, skill));
        if (snapshot == null) {
            return OptionalInt.empty();
        }
        Integer position = snapshot.positions().get(player);
        return position == null ? OptionalInt.empty() : OptionalInt.of(position);
    }

    @Override
    public void refresh() {
        Map<Key, Snapshot> built = new LinkedHashMap<>();
        int skills = 0;
        for (Skill skill : rules.catalogue().enabledSkills()) {
            skills++;
            Key key = new Key(Board.SKILL, skill.id().value());
            take(built, key, () -> querySkill(skill.id()));
        }
        Key total = new Key(Board.TOTAL, "");
        take(built, total, this::queryTotals);
        Snapshot totals = built.get(total);
        if (totals != null) {
            built.put(new Key(Board.AVERAGE, ""), averageOf(totals, skills));
        }
        this.snapshots = Map.copyOf(built);
    }

    @Override
    public void close() {
        task.cancel();
    }

    public int size() {
        return size;
    }

    private void take(Map<Key, Snapshot> into, Key key, java.util.function.Supplier<Snapshot> query) {
        try {
            into.put(key, query.get());
        } catch (RuntimeException failed) {
            logger.warn("Cannot refresh the leaderboard of {}", key, failed);
            Snapshot previous = snapshots.get(key);
            if (previous != null) {
                into.put(key, previous);
            }
        }
    }

    private Key keyOf(Board board, Optional<SkillId> skill) {
        return new Key(board, board == Board.SKILL ? skill.map(SkillId::value).orElse("") : "");
    }

    private Snapshot querySkill(SkillId skill) {
        return build(database.transaction(sql -> sql.query(
                perSkill,
                statement -> {
                    statement.setString(1, skill.value());
                    statement.setInt(2, size);
                },
                row -> new Row(
                        UUID.fromString(row.getString("player")),
                        nameOrEmpty(row.getString("name")),
                        row.getLong("experience"),
                        row.getInt("level")))));
    }

    private Snapshot queryTotals() {
        return build(database.transaction(sql -> sql.query(
                totals,
                statement -> statement.setInt(1, size),
                row -> new Row(
                        UUID.fromString(row.getString("player")),
                        nameOrEmpty(row.getString("name")),
                        row.getLong("experience"),
                        row.getInt("level")))));
    }

    private static Snapshot averageOf(Snapshot totals, int skills) {
        if (skills < 1) {
            return totals;
        }
        List<Standing> averaged = new ArrayList<>(totals.standings().size());
        for (Standing standing : totals.standings()) {
            averaged.add(new Standing(
                    standing.position(),
                    standing.player(),
                    standing.name(),
                    standing.experience() / skills,
                    standing.level() / skills));
        }
        return new Snapshot(List.copyOf(averaged), totals.positions());
    }

    private static Snapshot build(List<Row> rows) {
        List<Standing> standings = new ArrayList<>(rows.size());
        Map<UUID, Integer> positions = new HashMap<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            Row row = rows.get(index);
            int position = index + 1;
            standings.add(new Standing(position, row.player(), row.name(), row.experience(), row.level()));
            positions.put(row.player(), position);
        }
        return new Snapshot(List.copyOf(standings), Map.copyOf(positions));
    }

    private static String nameOrEmpty(@Nullable String name) {
        return name == null ? "" : name;
    }

    public String table() {
        return tables.progress();
    }

    private record Row(UUID player, String name, long experience, int level) {}
}
