package com.uxplima.skills.adapter.outbound.store;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.application.port.Clock;
import com.uxplima.skills.application.port.Ledgers;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlLedgers implements Ledgers {

    private static final String DISCOVERY = "discovery";
    private static final String CAPSTONE = "capstone";

    private final Database database;
    private final Clock clock;
    private final String insert;
    private final String select;
    private final String delete;

    public SqlLedgers(Database database, Tables tables, Clock clock) {
        this.database = Objects.requireNonNull(database, "database");
        this.clock = Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(tables, "tables");
        this.insert = "INSERT INTO " + tables.ledger() + " (player, skill, kind, entry, claimed_at)"
                + " VALUES (?, ?, ?, ?, ?)";
        this.select = "SELECT claimed_at FROM " + tables.ledger()
                + " WHERE player = ? AND skill = ? AND kind = ? AND entry = ?";
        this.delete = "DELETE FROM " + tables.ledger() + " WHERE player = ?";
    }

    @Override
    public boolean claimFirstTime(UUID player, SkillId skill, String key) {
        Objects.requireNonNull(key, "key");
        return claim(player, skill, DISCOVERY, key);
    }

    @Override
    public boolean claimCapstone(UUID player, SkillId skill) {
        return claim(player, skill, CAPSTONE, "");
    }

    @Override
    public boolean hasCapstone(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        return database.transaction(sql -> sql.queryFirst(
                        select,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, skill.value());
                            statement.setString(3, CAPSTONE);
                            statement.setString(4, "");
                        },
                        row -> row.getLong("claimed_at"))
                .isPresent());
    }

    @Override
    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        database.inTransaction(sql -> sql.update(delete, statement -> statement.setString(1, player.toString())));
    }

    private boolean claim(UUID player, SkillId skill, String kind, String entry) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        if (alreadyClaimed(player, skill, kind, entry)) {
            return false;
        }
        try {
            database.inTransaction(sql -> sql.update(insert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, skill.value());
                statement.setString(3, kind);
                statement.setString(4, entry);
                statement.setLong(5, clock.millis());
            }));
            return true;
        } catch (RuntimeException alreadyThere) {
            return false;
        }
    }

    private boolean alreadyClaimed(UUID player, SkillId skill, String kind, String entry) {
        return database.transaction(sql -> sql.queryFirst(
                        select,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, skill.value());
                            statement.setString(3, kind);
                            statement.setString(4, entry);
                        },
                        row -> row.getLong("claimed_at"))
                .isPresent());
    }
}
