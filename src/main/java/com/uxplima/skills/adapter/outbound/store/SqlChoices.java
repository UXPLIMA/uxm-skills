package com.uxplima.skills.adapter.outbound.store;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.skills.application.port.Choices;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlChoices implements Choices, Listener {

    private final Database database;
    private final Logger logger;
    private final String select;
    private final String insert;
    private final String delete;
    private final String deleteAll;

    private final Map<UUID, Set<SkillId>> online = new ConcurrentHashMap<>();
    private final DataSynchronizer sync;

    static final String CHANNEL = "uxmskills:choice";

    public SqlChoices(Database database, Tables tables, Logger logger, DataSynchronizer sync) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(tables, "tables");
        this.select = "SELECT skill FROM " + tables.choices() + " WHERE player = ?";
        this.insert = "INSERT INTO " + tables.choices() + " (player, skill) VALUES (?, ?)";
        this.delete = "DELETE FROM " + tables.choices() + " WHERE player = ? AND skill = ?";
        this.deleteAll = "DELETE FROM " + tables.choices() + " WHERE player = ?";
        sync.subscribe(CHANNEL, this::heard);
    }

    @Override
    public Set<SkillId> chosen(UUID player) {
        Objects.requireNonNull(player, "player");
        Set<SkillId> held = online.get(player);
        return held == null ? Set.of() : Set.copyOf(held);
    }

    @Override
    public boolean choose(UUID player, SkillId skill, int limit) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Set<SkillId> held = online.computeIfAbsent(player, ignored -> ConcurrentHashMap.newKeySet());
        if (held.contains(skill)) {
            return true;
        }
        if (limit > 0 && held.size() >= limit) {
            return false;
        }
        held.add(skill);
        database.inTransaction(sql -> sql.update(insert, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, skill.value());
        }));
        tell(player);
        return true;
    }

    @Override
    public void forget(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Set<SkillId> held = online.get(player);
        if (held != null) {
            held.remove(skill);
        }
        database.inTransaction(sql -> sql.update(delete, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, skill.value());
        }));
        tell(player);
    }

    @Override
    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        online.remove(player);
        database.inTransaction(sql -> sql.update(deleteAll, statement -> statement.setString(1, player.toString())));
        tell(player);
    }

    private void tell(UUID player) {
        try {
            sync.publish(CHANNEL, player.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the chosen skills of {} changed", player, notTold);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        try {
            online.put(player, read(player));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the chosen skills of {}. They will earn in every skill.", player, unreadable);
            online.remove(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        online.remove(event.getPlayer().getUniqueId());
    }

    private Set<SkillId> read(UUID player) {
        Set<SkillId> held = ConcurrentHashMap.newKeySet();
        held.addAll(database.transaction(sql -> new LinkedHashSet<>(sql.query(
                select,
                statement -> statement.setString(1, player.toString()),
                row -> SkillId.of(row.getString("skill"))))));
        return held;
    }

    private void heard(String message) {
        UUID player = UUID.fromString(message);
        if (!online.containsKey(player)) {
            return;
        }
        Set<SkillId> fresh = read(player);
        online.computeIfPresent(player, (ignored, held) -> fresh);
    }
}
