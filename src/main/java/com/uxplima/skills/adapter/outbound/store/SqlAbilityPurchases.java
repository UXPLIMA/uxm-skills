package com.uxplima.skills.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.skills.application.port.AbilityPurchases;
import com.uxplima.skills.domain.AbilityId;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.storage.sql.Database;
import org.slf4j.Logger;

public final class SqlAbilityPurchases implements AbilityPurchases {

    private final Database database;
    private final Logger logger;

    private final String selectSkill;
    private final String selectOne;
    private final String upsert;
    private final String deleteOne;
    private final String deleteSkill;
    private final String deleteAll;

    public SqlAbilityPurchases(Database database, Tables tables, Logger logger) {
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(tables, "tables");
        String table = tables.points();
        this.selectSkill = "SELECT ability, level FROM " + table + " WHERE player = ? AND skill = ?";
        this.selectOne = "SELECT level FROM " + table + " WHERE player = ? AND ability = ?";
        this.upsert = database.dialect()
                .upsert(table, List.of("player", "ability"), List.of("player", "skill", "ability", "level"));
        this.deleteOne = "DELETE FROM " + table + " WHERE player = ? AND ability = ?";
        this.deleteSkill = "DELETE FROM " + table + " WHERE player = ? AND skill = ?";
        this.deleteAll = "DELETE FROM " + table + " WHERE player = ?";
    }

    @Override
    public Map<AbilityId, Integer> of(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        try {
            List<Row> rows = database.transaction(sql -> sql.query(
                    selectSkill,
                    statement -> {
                        statement.setString(1, player.toString());
                        statement.setString(2, skill.value());
                    },
                    row -> new Row(row.getString("ability"), row.getInt("level"))));
            Map<AbilityId, Integer> bought = new LinkedHashMap<>();
            for (Row row : rows) {
                read(row, bought);
            }
            return Map.copyOf(bought);
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read what {} has bought in {}. Nothing is open.", player, skill.value(), unreadable);
            return Map.of();
        }
    }

    @Override
    public int levelOf(UUID player, AbilityId ability) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ability, "ability");
        try {
            List<Integer> levels = database.transaction(sql -> sql.query(
                    selectOne,
                    statement -> {
                        statement.setString(1, player.toString());
                        statement.setString(2, ability.value());
                    },
                    row -> row.getInt("level")));
            return levels.isEmpty() ? 0 : Math.max(0, levels.get(0));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read what {} has bought in {}. It is closed.", player, ability.value(), unreadable);
            return 0;
        }
    }

    @Override
    public void set(UUID player, SkillId skill, AbilityId ability, int level) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(ability, "ability");
        try {
            if (level <= 0) {
                database.inTransaction(sql -> sql.update(deleteOne, statement -> {
                    statement.setString(1, player.toString());
                    statement.setString(2, ability.value());
                }));
                return;
            }
            database.inTransaction(sql -> sql.update(upsert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, skill.value());
                statement.setString(3, ability.value());
                statement.setInt(4, level);
            }));
        } catch (RuntimeException unwritable) {
            logger.warn("Cannot write what {} bought in {}.", player, ability.value(), unwritable);
        }
    }

    @Override
    public void refund(UUID player, SkillId skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        try {
            database.inTransaction(sql -> sql.update(deleteSkill, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, skill.value());
            }));
        } catch (RuntimeException unwritable) {
            logger.warn("Cannot refund the points of {} in {}.", player, skill.value(), unwritable);
        }
    }

    @Override
    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            database.inTransaction(
                    sql -> sql.update(deleteAll, statement -> statement.setString(1, player.toString())));
        } catch (RuntimeException unwritable) {
            logger.warn("Cannot clear what {} bought.", player, unwritable);
        }
    }

    private record Row(String ability, int level) {}

    private static void read(Row row, Map<AbilityId, Integer> bought) {
        try {
            bought.put(AbilityId.of(row.ability()), Math.max(0, row.level()));
        } catch (IllegalArgumentException goneSinceItWasBought) {
            // ignored
        }
    }
}
