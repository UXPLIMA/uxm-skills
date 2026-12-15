package com.uxplima.skills.adapter.outbound.store;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.skills.application.port.ProgressRepository;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.TxSql;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlProgressRepository implements ProgressRepository, Listener {

    private final Database database;
    private final Tables tables;
    private final RulesSource rules;
    private final Logger logger;

    private final String selectOne;
    private final String selectAll;
    private final String updateOne;
    private final String insertOne;
    private final String deleteAll;
    private final String upsertName;

    private final Map<UUID, Map<SkillId, SkillProgress>> online = new ConcurrentHashMap<>();

    private final Map<UUID, Long> reads = new ConcurrentHashMap<>();

    private final Map<Player, Long> sessionRead = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private final Map<UUID, Object> locks = new ConcurrentHashMap<>();
    private final Set<UUID> inactive = ConcurrentHashMap.newKeySet();
    private final DataSynchronizer sync;

    static final String CHANNEL = "uxmskills:progress";

    public SqlProgressRepository(
            Database database, Tables tables, RulesSource rules, Logger logger, DataSynchronizer sync) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.database = Objects.requireNonNull(database, "database");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.logger = Objects.requireNonNull(logger, "logger");
        String progress = tables.progress();
        this.selectOne = "SELECT experience FROM " + progress + " WHERE player = ? AND skill = ?";
        this.selectAll = "SELECT skill, experience FROM " + progress + " WHERE player = ?";
        this.updateOne = "UPDATE " + progress + " SET experience = ?, level = ? WHERE player = ? AND skill = ?";
        this.insertOne = "INSERT INTO " + progress + " (player, skill, experience, level) VALUES (?, ?, ?, ?)";
        this.deleteAll = "DELETE FROM " + progress + " WHERE player = ?";
        this.upsertName = database.dialect().upsert(tables.names(), "player", List.of("player", "name", "hidden"));
        sync.subscribe(CHANNEL, this::heard);
    }

    @Override
    public SkillProgress find(UUID owner, SkillId skill) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(skill, "skill");
        Optional<SkillProgress> held = peek(owner, skill);
        if (held.isPresent()) {
            return held.get();
        }
        return database.transaction(sql -> readOne(sql, owner, skill))
                .orElseGet(() -> SkillProgress.empty(owner, skill));
    }

    @Override
    public Optional<SkillProgress> peek(UUID owner, SkillId skill) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(skill, "skill");
        Map<SkillId, SkillProgress> rows = online.get(owner);
        return rows == null ? Optional.empty() : Optional.ofNullable(rows.get(skill));
    }

    @Override
    public Map<SkillId, SkillProgress> findAll(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        Map<SkillId, SkillProgress> rows = online.get(owner);
        if (rows != null) {
            return Map.copyOf(rows);
        }
        return Map.copyOf(database.transaction(sql -> readAll(sql, owner)));
    }

    @Override
    public Applied apply(UUID owner, SkillId skill, UnaryOperator<SkillProgress> change) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(change, "change");
        synchronized (lockFor(owner)) {
            Applied applied = database.transaction(sql -> {
                SkillProgress before = readOne(sql, owner, skill).orElseGet(() -> SkillProgress.empty(owner, skill));
                SkillProgress after = Objects.requireNonNull(change.apply(before), "change returned null");
                if (!after.equals(before)) {
                    write(sql, after, levelOf(after));
                }
                return new Applied(before, after);
            });
            Map<SkillId, SkillProgress> rows = online.get(owner);
            if (rows != null) {
                rows.put(skill, applied.after());
            }
            if (!applied.after().equals(applied.before())) {
                tell(owner);
            }
            return applied;
        }
    }

    @Override
    public void clear(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (lockFor(owner)) {
            database.inTransaction(sql -> sql.update(deleteAll, statement -> statement.setString(1, owner.toString())));
            Map<SkillId, SkillProgress> rows = online.get(owner);
            if (rows != null) {
                rows.clear();
            }
            tell(owner);
        }
    }

    private void tell(UUID owner) {
        try {
            sync.publish(CHANNEL, owner.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the skills of {} changed", owner, notTold);
        }
    }

    private void heard(String message) {
        UUID owner = UUID.fromString(message);
        if (!online.containsKey(owner)) {
            return;
        }
        synchronized (lockFor(owner)) {
            Map<SkillId, SkillProgress> fresh = database.transaction(sql -> readAll(sql, owner));
            online.computeIfPresent(owner, (ignored, held) -> new ConcurrentHashMap<>(fresh));
        }
    }

    @Override
    public void rememberName(UUID owner, String name) {
        rememberName(owner, name, false);
    }

    public void rememberName(UUID owner, String name, boolean hidden) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        database.inTransaction(sql -> sql.update(upsertName, statement -> {
            statement.setString(1, owner.toString());
            statement.setString(2, name);
            statement.setInt(3, hidden ? 1 : 0);
        }));
    }

    @Override
    public boolean isActiveFor(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return !inactive.contains(owner);
    }

    public boolean tryAgainFor(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        if (!inactive.contains(owner)) {
            return true;
        }
        try {
            Map<SkillId, SkillProgress> rows = database.transaction(sql -> readAll(sql, owner));
            online.put(owner, new ConcurrentHashMap<>(rows));
            inactive.remove(owner);
            logger.info("The skills of {} were read on a retry. uxmSkills is recording for them again.", owner);
            return true;
        } catch (RuntimeException stillUnreadable) {
            return false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        try {
            Map<SkillId, SkillProgress> rows = database.transaction(sql -> readAll(sql, player));
            online.put(player, new ConcurrentHashMap<>(rows));
            reads.merge(player, 1L, Long::sum);
            inactive.remove(player);
            rememberName(player, event.getName());
        } catch (RuntimeException unreadable) {
            inactive.add(player);
            online.remove(player);
            logger.warn(
                    "Cannot read the skills of {}. They will play with uxmSkills inactive, and their rows are"
                            + " left exactly as they are.",
                    player,
                    unreadable);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Long read = reads.get(event.getPlayer().getUniqueId());
        if (read != null) {
            sessionRead.put(event.getPlayer(), read);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        Long joinedOn = sessionRead.remove(event.getPlayer());
        if (joinedOn != null && !joinedOn.equals(reads.get(player))) {
            return;
        }
        online.remove(player);
        locks.remove(player);
        inactive.remove(player);
    }

    public int recalculateLevels() {
        List<SkillProgress> rows = database.transaction(sql -> sql.query(
                "SELECT player, skill, experience FROM " + tables.progress(),
                statement -> {},
                row -> new SkillProgress(
                        UUID.fromString(row.getString("player")),
                        SkillId.of(row.getString("skill")),
                        row.getLong("experience"))));
        database.inTransaction(sql -> {
            for (SkillProgress row : rows) {
                sql.update(updateOne, statement -> {
                    statement.setLong(1, row.experience());
                    statement.setInt(2, levelOf(row));
                    statement.setString(3, row.owner().toString());
                    statement.setString(4, row.skill().value());
                });
            }
        });
        return rows.size();
    }

    public int loaded() {
        return online.size();
    }

    private int levelOf(SkillProgress progress) {
        return rules.catalogue()
                .skill(progress.skill())
                .map(Skill::curve)
                .map(curve -> curve.levelFor(Math.min(progress.experience(), curve.maximumTotal())))
                .orElse(1);
    }

    private Object lockFor(UUID owner) {
        return locks.computeIfAbsent(owner, ignored -> new Object());
    }

    private Optional<SkillProgress> readOne(TxSql sql, UUID owner, SkillId skill) {
        return sql.queryFirst(
                selectOne,
                statement -> {
                    statement.setString(1, owner.toString());
                    statement.setString(2, skill.value());
                },
                row -> new SkillProgress(owner, skill, row.getLong("experience")));
    }

    private Map<SkillId, SkillProgress> readAll(TxSql sql, UUID owner) {
        Map<SkillId, SkillProgress> rows = new HashMap<>();
        List<SkillProgress> found = sql.query(
                selectAll,
                statement -> statement.setString(1, owner.toString()),
                row -> new SkillProgress(owner, SkillId.of(row.getString("skill")), row.getLong("experience")));
        for (SkillProgress row : found) {
            rows.put(row.skill(), row);
        }
        return rows;
    }

    private void write(TxSql sql, SkillProgress progress, int level) {
        int changed = sql.update(updateOne, statement -> {
            statement.setLong(1, progress.experience());
            statement.setInt(2, level);
            statement.setString(3, progress.owner().toString());
            statement.setString(4, progress.skill().value());
        });
        if (changed > 0) {
            return;
        }
        sql.update(insertOne, statement -> {
            statement.setString(1, progress.owner().toString());
            statement.setString(2, progress.skill().value());
            statement.setLong(3, progress.experience());
            statement.setInt(4, level);
        });
    }
}
