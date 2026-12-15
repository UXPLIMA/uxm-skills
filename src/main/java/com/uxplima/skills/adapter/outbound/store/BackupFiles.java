package com.uxplima.skills.adapter.outbound.store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import com.uxplima.skills.domain.SkillId;
import com.uxplima.skills.domain.SkillProgress;
import com.uxplima.uxmlib.storage.sql.Database;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class BackupFiles {

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss").withZone(ZoneId.systemDefault());

    private static final String SUFFIX = ".conf";

    private final Path folder;
    private final Tables tables;

    public BackupFiles(Path folder, Tables tables) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    public record Result(Path file, int rows, int players) {

        public Result {
            Objects.requireNonNull(file, "file");
        }
    }

    public Result write(Database database, String reason) throws IOException, ConfigurateException {
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(reason, "reason");
        List<Row> rows = readRows(database);
        Files.createDirectories(folder);
        Path file = folder.resolve(STAMP.format(Instant.now()) + "-" + reason + SUFFIX);
        HoconConfigurationLoader loader =
                HoconConfigurationLoader.builder().path(file).build();
        CommentedConfigurationNode root = loader.createNode();
        java.util.Set<String> players = new java.util.LinkedHashSet<>();
        for (Row row : rows) {
            players.add(row.player());
            root.node("players", row.player(), row.skill()).set(row.experience());
        }
        root.node("written-at").set(Instant.now().toEpochMilli());
        loader.save(root);
        return new Result(file, rows.size(), players.size());
    }

    public Result read(Database database, Path file, java.util.function.BiConsumer<UUID, SkillProgress> into)
            throws ConfigurateException {
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(into, "into");
        CommentedConfigurationNode root =
                HoconConfigurationLoader.builder().path(file).build().load();
        int rows = 0;
        int players = 0;
        for (var player : root.node("players").childrenMap().entrySet()) {
            UUID owner = UUID.fromString(String.valueOf(player.getKey()));
            players++;
            for (var skill : player.getValue().childrenMap().entrySet()) {
                SkillId id = SkillId.of(String.valueOf(skill.getKey()));
                into.accept(owner, new SkillProgress(owner, id, skill.getValue().getLong(0L)));
                rows++;
            }
        }
        return new Result(file, rows, players);
    }

    public int prune(int keep) throws IOException {
        if (keep < 1) {
            throw new IllegalArgumentException("at least one backup must be kept, got: " + keep);
        }
        List<Path> files = list();
        if (files.size() <= keep) {
            return 0;
        }
        int deleted = 0;
        for (Path file : files.subList(keep, files.size())) {
            Files.deleteIfExists(file);
            deleted++;
        }
        return deleted;
    }

    public List<Path> list() throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(SUFFIX))
                    .sorted(Comparator.comparing(
                                    (Path path) -> path.getFileName().toString())
                            .reversed())
                    .toList();
        }
    }

    public Path folder() {
        return folder;
    }

    private List<Row> readRows(Database database) {
        List<Row> rows = new ArrayList<>();
        rows.addAll(database.transaction(sql -> sql.query(
                "SELECT player, skill, experience FROM " + tables.progress(),
                statement -> {},
                row -> new Row(row.getString("player"), row.getString("skill"), row.getLong("experience")))));
        return rows;
    }

    private record Row(String player, String skill, long experience) {}
}
