package com.uxplima.skills.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.skills.application.port.BoostStore;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlBoostStore implements BoostStore {

    private static final UUID EVERYBODY = new UUID(0L, 0L);

    private final Database database;
    private final String upsert;
    private final String select;
    private final String delete;
    private final String deleteEvery;

    public SqlBoostStore(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        Objects.requireNonNull(tables, "tables");
        this.upsert = database.dialect().upsert(tables.boosts(), "owner", List.of("owner", "multiplier", "expires_at"));
        this.select = "SELECT multiplier, expires_at FROM " + tables.boosts() + " WHERE owner = ?";
        this.delete = "DELETE FROM " + tables.boosts() + " WHERE owner = ?";
        this.deleteEvery = "DELETE FROM " + tables.boosts();
    }

    @Override
    public Optional<Boost> find(UUID player) {
        Objects.requireNonNull(player, "player");
        return read(player);
    }

    @Override
    public Optional<Boost> server() {
        return read(EVERYBODY);
    }

    @Override
    public void put(UUID player, Boost boost) {
        Objects.requireNonNull(player, "player");
        write(player, boost);
    }

    @Override
    public void putServer(Boost boost) {
        write(EVERYBODY, boost);
    }

    @Override
    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        remove(player);
    }

    @Override
    public void clearServer() {
        remove(EVERYBODY);
    }

    @Override
    public int clearEvery() {
        return database.transaction(sql -> sql.update(deleteEvery, statement -> {}));
    }

    private Optional<Boost> read(UUID owner) {
        return database.transaction(sql -> sql.queryFirst(
                select,
                statement -> statement.setString(1, owner.toString()),
                row -> new Boost(row.getDouble("multiplier"), Instant.ofEpochMilli(row.getLong("expires_at")))));
    }

    private void write(UUID owner, Boost boost) {
        Objects.requireNonNull(boost, "boost");
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, owner.toString());
            statement.setDouble(2, boost.multiplier());
            statement.setLong(3, boost.expiresAt().toEpochMilli());
        }));
    }

    private void remove(UUID owner) {
        database.inTransaction(sql -> sql.update(delete, statement -> statement.setString(1, owner.toString())));
    }
}
