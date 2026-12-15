package com.uxplima.skills.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.application.port.ResourceStore;
import com.uxplima.skills.domain.resource.ResourceId;
import com.uxplima.uxmlib.storage.sql.Database;
import org.slf4j.Logger;

public final class SqlResources implements ResourceStore {

    private final Database database;

    private final Logger logger;

    private final String select;
    private final String upsert;
    private final String delete;

    public SqlResources(Database database, Tables tables, Logger logger) {
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(tables, "tables");
        this.select = "SELECT resource, amount FROM " + tables.resources() + " WHERE player = ?";
        this.upsert = database.dialect()
                .upsert(tables.resources(), List.of("player", "resource"), List.of("player", "resource", "amount"));
        this.delete = "DELETE FROM " + tables.resources() + " WHERE player = ?";
    }

    @Override
    public Map<ResourceId, Double> load(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            List<Row> rows = database.transaction(sql -> sql.query(
                    select,
                    statement -> statement.setString(1, player.toString()),
                    row -> new Row(row.getString("resource"), row.getDouble("amount"))));
            Map<ResourceId, Double> held = new LinkedHashMap<>();
            for (Row row : rows) {
                read(row, held);
            }
            return Map.copyOf(held);
        } catch (RuntimeException unreadable) {
            logger.warn(
                    "Cannot read the resource pools of {}. They start at the file's own figure.", player, unreadable);
            return Map.of();
        }
    }

    private static void read(Row row, Map<ResourceId, Double> held) {
        try {
            held.put(ResourceId.of(row.resource()), row.amount());
        } catch (IllegalArgumentException notAResource) {
            // ignored
        }
    }

    @Override
    public void save(UUID player, ResourceId resource, double amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(resource, "resource");
        try {
            database.inTransaction(sql -> sql.update(upsert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, resource.value());
                statement.setDouble(3, amount);
            }));
        } catch (RuntimeException unwritable) {
            logger.warn("Cannot write {} for {}. The pool in memory is unchanged.", resource, player, unwritable);
        }
    }

    @Override
    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            database.inTransaction(sql -> sql.update(delete, statement -> statement.setString(1, player.toString())));
        } catch (RuntimeException unwritable) {
            logger.warn("Cannot clear the resource pools of {}.", player, unwritable);
        }
    }

    private record Row(String resource, double amount) {}
}
