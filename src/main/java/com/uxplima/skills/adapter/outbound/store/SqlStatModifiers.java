package com.uxplima.skills.adapter.outbound.store;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.ItemBonuses;
import com.uxplima.skills.application.port.StatModifiers;
import com.uxplima.skills.domain.StatId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlStatModifiers implements StatModifiers {

    private static final long FOREVER = Long.MAX_VALUE;

    private final Database database;
    private final Clock clock;
    private final ItemBonuses items;

    private final String select;
    private final String selectAll;
    private final String upsert;
    private final String delete;
    private final String deleteAll;
    private final String deleteExpired;

    public SqlStatModifiers(Database database, Tables tables, Clock clock, ItemBonuses items) {
        this.database = Objects.requireNonNull(database, "database");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.items = Objects.requireNonNull(items, "items");
        Objects.requireNonNull(tables, "tables");
        this.select = "SELECT id, amount, expires_at FROM " + tables.modifiers()
                + " WHERE player = ? AND stat = ? AND expires_at > ?";
        this.selectAll = "SELECT stat, id, amount, expires_at FROM " + tables.modifiers()
                + " WHERE player = ? AND expires_at > ?";
        this.upsert = database.dialect()
                .upsert(
                        tables.modifiers(),
                        List.of("player", "stat", "id"),
                        List.of("player", "stat", "id", "amount", "expires_at"));
        this.delete = "DELETE FROM " + tables.modifiers() + " WHERE player = ? AND stat = ? AND id = ?";
        this.deleteAll = "DELETE FROM " + tables.modifiers() + " WHERE player = ?";
        this.deleteExpired = "DELETE FROM " + tables.modifiers() + " WHERE expires_at <= ?";
    }

    @Override
    public List<Entry> of(UUID player, StatId stat) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(stat, "stat");
        long now = clock.millis();
        List<Entry> found = new ArrayList<>(database.transaction(sql -> sql.query(
                select,
                statement -> {
                    statement.setString(1, player.toString());
                    statement.setString(2, stat.value());
                    statement.setLong(3, now);
                },
                row -> new Entry(
                        row.getString("id"), stat, row.getDouble("amount"), row.getLong("expires_at") != FOREVER))));
        found.addAll(fromItems(player, stat));
        return List.copyOf(found);
    }

    private List<Entry> fromItems(UUID player, StatId stat) {
        List<Entry> found = new ArrayList<>();
        double held = items.held(player) - 1.0d;
        if (held != 0.0d) {
            found.add(new Entry("held-item", stat, held, false));
        }
        double worn = items.worn(player) - 1.0d;
        if (worn != 0.0d) {
            found.add(new Entry("worn-armour", stat, worn, false));
        }
        double named = items.statFrom(player, stat);
        if (named != 0.0d) {
            found.add(new Entry("item-stat", stat, named, false));
        }
        return found;
    }

    @Override
    public Map<StatId, List<Entry>> of(UUID player, List<StatId> stats) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(stats, "stats");
        long now = clock.millis();
        List<Entry> rows = database.transaction(sql -> sql.query(
                selectAll,
                statement -> {
                    statement.setString(1, player.toString());
                    statement.setLong(2, now);
                },
                row -> new Entry(
                        row.getString("id"),
                        new StatId(row.getString("stat")),
                        row.getDouble("amount"),
                        row.getLong("expires_at") != FOREVER)));
        Map<StatId, List<Entry>> found = new LinkedHashMap<>();
        for (StatId stat : stats) {
            List<Entry> mine = new ArrayList<>();
            for (Entry entry : rows) {
                if (entry.stat().equals(stat)) {
                    mine.add(entry);
                }
            }
            mine.addAll(fromItems(player, stat));
            found.put(stat, List.copyOf(mine));
        }
        return Map.copyOf(found);
    }

    @Override
    public double totalFor(UUID player, StatId stat) {
        double total = 0.0d;
        for (Entry entry : of(player, stat)) {
            total += entry.amount();
        }
        return total;
    }

    @Override
    public void add(UUID player, StatId stat, String id, double amount, Duration duration) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(duration, "duration");
        long expires = duration.isZero() || duration.isNegative() ? FOREVER : clock.millis() + duration.toMillis();
        database.inTransaction(sql -> {
            sql.update(deleteExpired, statement -> statement.setLong(1, clock.millis()));
            sql.update(upsert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, stat.value());
                statement.setString(3, id);
                statement.setDouble(4, amount);
                statement.setLong(5, expires);
            });
        });
    }

    @Override
    public void remove(UUID player, StatId stat, String id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(id, "id");
        database.inTransaction(sql -> sql.update(delete, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, stat.value());
            statement.setString(3, id);
        }));
    }

    @Override
    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        database.inTransaction(sql -> sql.update(deleteAll, statement -> statement.setString(1, player.toString())));
    }
}
