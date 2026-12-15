package com.uxplima.skills.adapter.outbound.content;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class ContentEditor {

    public static final Set<String> FOLDERS = Set.of("skills", "sources", "abilities", "stats", "menus", "resources");

    private static final String TEMPLATES = "editor/new-";

    private final Path dataFolder;

    private final Runnable afterWrite;

    public ContentEditor(Path dataFolder, Runnable afterWrite) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.afterWrite = Objects.requireNonNull(afterWrite, "afterWrite");
    }

    public sealed interface Result {

        record Written(String folder, String file, String key, String value) implements Result {}

        record Read(String folder, String file, String key, String value) implements Result {}

        record Listed(String folder, List<String> files) implements Result {}

        record Keys(String folder, String file, List<Entry> entries) implements Result {

            public Keys {
                entries = List.copyOf(entries);
            }
        }

        record NoFolder(String folder, Set<String> allowed) implements Result {}

        record NoFile(String folder, String file) implements Result {}

        record NoKey(String folder, String file, String key) implements Result {}

        record Failed(String folder, String file, String reason) implements Result {}

        record Created(String folder, String file) implements Result {}

        record Exists(String folder, String file) implements Result {}

        record BadName(String folder, String file) implements Result {}

        record NoTemplate(String folder) implements Result {}

        record Deleted(String folder, String file) implements Result {}
    }

    public Result list(String folder) {
        Objects.requireNonNull(folder, "folder");
        if (!FOLDERS.contains(folder)) {
            return new Result.NoFolder(folder, FOLDERS);
        }
        Path where = dataFolder.resolve(folder);
        if (!Files.isDirectory(where)) {
            return new Result.Listed(folder, List.of());
        }
        List<String> found = new ArrayList<>();
        try (var files = Files.list(where)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                if (name.endsWith(".conf")) {
                    found.add(name.substring(0, name.length() - ".conf".length()));
                }
            }
        } catch (IOException unreadable) {
            return new Result.Failed(folder, "", String.valueOf(unreadable.getMessage()));
        }
        found.sort(String::compareTo);
        return new Result.Listed(folder, List.copyOf(found));
    }

    public Result create(String folder, String file) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(file, "file");
        if (!FOLDERS.contains(folder)) {
            return new Result.NoFolder(folder, FOLDERS);
        }
        if (!isPlainName(file)) {
            return new Result.BadName(folder, file);
        }
        Path where = dataFolder.resolve(folder).resolve(file + ".conf");
        if (Files.isRegularFile(where)) {
            return new Result.Exists(folder, file);
        }
        String resource = TEMPLATES + folder + ".conf";
        try (InputStream template = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (template == null) {
                return new Result.NoTemplate(folder);
            }
            Files.createDirectories(where.getParent());
            Files.copy(template, where);
        } catch (IOException unwritable) {
            return new Result.Failed(folder, file, String.valueOf(unwritable.getMessage()));
        }
        afterWrite.run();
        return new Result.Created(folder, file);
    }

    public Result delete(String folder, String file) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(file, "file");
        if (!FOLDERS.contains(folder)) {
            return new Result.NoFolder(folder, FOLDERS);
        }
        if (!isPlainName(file)) {
            return new Result.BadName(folder, file);
        }
        if (!canCreateIn(folder)) {
            return new Result.NoTemplate(folder);
        }
        Path where = dataFolder.resolve(folder).resolve(file + ".conf");
        if (!Files.isRegularFile(where)) {
            return new Result.NoFile(folder, file);
        }
        try {
            Files.delete(where);
        } catch (IOException undeletable) {
            return new Result.Failed(folder, file, String.valueOf(undeletable.getMessage()));
        }
        afterWrite.run();
        return new Result.Deleted(folder, file);
    }

    public boolean canCreateIn(String folder) {
        Objects.requireNonNull(folder, "folder");
        return FOLDERS.contains(folder)
                && getClass().getClassLoader().getResource(TEMPLATES + folder + ".conf") != null;
    }

    public record Entry(String key, String value) {

        public Entry {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
        }
    }

    public Result keys(String folder, String file) {
        Optional<Path> where = fileFor(folder, file);
        if (where.isEmpty()) {
            return missing(folder, file);
        }
        ConfigurationNode root;
        try {
            root = load(where.get());
        } catch (ConfigurateException unreadable) {
            return new Result.Failed(folder, file, String.valueOf(unreadable.getMessage()));
        }
        List<Entry> found = new ArrayList<>();
        collect(root, "", found);
        return new Result.Keys(folder, file, List.copyOf(found));
    }

    private static void collect(ConfigurationNode node, String prefix, List<Entry> out) {
        if (node.isMap()) {
            for (var child : node.childrenMap().entrySet()) {
                String key = String.valueOf(child.getKey());
                collect(child.getValue(), prefix.isEmpty() ? key : prefix + "." + key, out);
            }
            return;
        }
        if (!prefix.isEmpty() && !node.isList() && !node.virtual()) {
            out.add(new Entry(prefix, written(node)));
        }
    }

    public Result show(String folder, String file, String key) {
        Optional<Path> where = fileFor(folder, file);
        if (where.isEmpty()) {
            return missing(folder, file);
        }
        ConfigurationNode root;
        try {
            root = load(where.get());
        } catch (ConfigurateException unreadable) {
            return new Result.Failed(folder, file, String.valueOf(unreadable.getMessage()));
        }
        ConfigurationNode found = root.node(pathOf(key));
        if (found.virtual()) {
            return new Result.NoKey(folder, file, key);
        }
        return new Result.Read(folder, file, key, written(found));
    }

    public Result set(String folder, String file, String key, String value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        Optional<Path> where = fileFor(folder, file);
        if (where.isEmpty()) {
            return missing(folder, file);
        }
        try {
            HoconConfigurationLoader loader =
                    HoconConfigurationLoader.builder().path(where.get()).build();
            CommentedConfigurationNode root = loader.load();
            ConfigurationNode found = root.node(pathOf(key));
            if (found.virtual()) {
                return new Result.NoKey(folder, file, key);
            }
            found.set(reading(value));
            loader.save(root);
        } catch (ConfigurateException unwritable) {
            return new Result.Failed(folder, file, String.valueOf(unwritable.getMessage()));
        }
        afterWrite.run();
        return new Result.Written(folder, file, key, value);
    }

    private static Object reading(String value) {
        String trimmed = value.trim();
        if ("true".equalsIgnoreCase(trimmed) || "false".equalsIgnoreCase(trimmed)) {
            return Boolean.parseBoolean(trimmed);
        }
        try {
            return Long.valueOf(trimmed);
        } catch (NumberFormatException notAWholeNumber) {
            // ignored
        }
        try {
            return Double.valueOf(trimmed);
        } catch (NumberFormatException notANumber) {
            return value;
        }
    }

    private static String written(ConfigurationNode node) {
        if (node.isList() || node.isMap()) {
            return String.valueOf(node.childrenMap().isEmpty() ? node.childrenList() : node.childrenMap());
        }
        return String.valueOf(node.raw());
    }

    private Result missing(String folder, String file) {
        return FOLDERS.contains(folder) ? new Result.NoFile(folder, file) : new Result.NoFolder(folder, FOLDERS);
    }

    private Optional<Path> fileFor(String folder, String file) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(file, "file");
        if (!FOLDERS.contains(folder) || !isPlainName(file)) {
            return Optional.empty();
        }
        Path where = dataFolder.resolve(folder).resolve(file + ".conf");
        return Files.isRegularFile(where) ? Optional.of(where) : Optional.empty();
    }

    private static boolean isPlainName(String file) {
        if (file.isEmpty() || file.length() > 64) {
            return false;
        }
        for (int at = 0; at < file.length(); at++) {
            char letter = file.charAt(at);
            boolean plain = (letter >= 'a' && letter <= 'z')
                    || (letter >= 'A' && letter <= 'Z')
                    || (letter >= '0' && letter <= '9')
                    || letter == '-'
                    || letter == '_';
            if (!plain) {
                return false;
            }
        }
        return true;
    }

    private static Object[] pathOf(String key) {
        return (Object[]) key.split("\\.", -1);
    }

    private static ConfigurationNode load(Path file) throws ConfigurateException {
        return HoconConfigurationLoader.builder().path(file).build().load();
    }

    public static List<String> folders() {
        List<String> sorted = new ArrayList<>(FOLDERS);
        sorted.sort(String::compareTo);
        return List.copyOf(sorted);
    }

    public static boolean isEditable(String folder) {
        return FOLDERS.contains(folder.toLowerCase(Locale.ROOT));
    }
}
