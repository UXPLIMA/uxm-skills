package com.uxplima.skills.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import com.uxplima.skills.domain.SkillId;

public final class AuraSkillsImport {

    public record Row(UUID player, SkillId skill, long experience) {

        public Row {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(skill, "skill");
        }
    }

    public record Found(List<Row> rows, int players, List<String> problems) {

        public Found {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }

        public boolean isEmpty() {
            return rows.isEmpty();
        }
    }

    public static final String USERDATA = "userdata";

    private final Path pluginsFolder;

    public AuraSkillsImport(Path pluginsFolder) {
        this.pluginsFolder = Objects.requireNonNull(pluginsFolder, "pluginsFolder");
    }

    public Found read(String folderName) {
        Objects.requireNonNull(folderName, "folderName");
        Path userdata = pluginsFolder.resolve(folderName).resolve(USERDATA);
        if (!Files.isDirectory(userdata)) {
            return new Found(
                    List.of(), 0, List.of("no folder at " + userdata + "; there is nothing here to import from"));
        }
        List<Row> rows = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        int players = 0;
        for (Path file : files(userdata, problems)) {
            Optional<UUID> owner = accountOf(file);
            if (owner.isEmpty()) {
                problems.add(file.getFileName() + " is not named for an account and was skipped");
                continue;
            }
            players++;
            readOne(file, owner.get(), rows, problems);
        }
        return new Found(rows, players, problems);
    }

    private void readOne(Path file, UUID owner, List<Row> rows, List<String> problems) {
        try {
            YamlConfiguration read = YamlConfiguration.loadConfiguration(file.toFile());
            ConfigurationSection skills = read.getConfigurationSection("skills");
            if (skills == null) {
                return;
            }
            for (String key : skills.getKeys(false)) {
                String name = key.toLowerCase(Locale.ROOT);
                experienceOf(skills, key)
                        .ifPresentOrElse(
                                experience -> rows.add(new Row(owner, SkillId.of(name), experience)),
                                () -> problems.add(file.getFileName() + " has a skill '" + name
                                        + "' this reader does not understand, and it was skipped"));
            }
        } catch (RuntimeException unreadable) {
            problems.add(file.getFileName() + " could not be read: " + unreadable.getMessage());
        }
    }

    private static Optional<Long> experienceOf(ConfigurationSection skills, String key) {
        Object value = skills.get(key);
        if (value instanceof Number number) {
            return Optional.of(Math.max(0L, number.longValue()));
        }
        ConfigurationSection block = skills.getConfigurationSection(key);
        if (block == null) {
            return Optional.empty();
        }
        for (String inner : List.of("xp", "experience")) {
            Object found = block.get(inner);
            if (found instanceof Number number) {
                return Optional.of(Math.max(0L, number.longValue()));
            }
        }
        return Optional.empty();
    }

    private static Optional<UUID> accountOf(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        try {
            return Optional.of(UUID.fromString(dot < 0 ? name : name.substring(0, dot)));
        } catch (IllegalArgumentException notAnAccount) {
            return Optional.empty();
        }
    }

    private static List<Path> files(Path folder, List<String> problems) {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".yml"))
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            problems.add("cannot read " + folder + ": " + unreadable.getMessage());
            return List.of();
        }
    }
}
