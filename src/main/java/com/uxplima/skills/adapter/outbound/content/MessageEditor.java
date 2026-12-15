package com.uxplima.skills.adapter.outbound.content;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class MessageEditor {

    public static final String OVERRIDE = "overrides";

    private static final Pattern TOKEN = Pattern.compile("<([a-z][a-z0-9_]*)>");

    private final Path messages;

    private final Map<UUID, Map<String, String>> read = new ConcurrentHashMap<>();

    public MessageEditor(Path messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public sealed interface Result {

        record Written(String key, String text) implements Result {}

        record Read(String key, String text) implements Result {}

        record NoKey(String key) implements Result {}

        record UnknownTokens(String key, Set<String> unknown, Set<String> allowed) implements Result {}

        record ChangedUnderneath(String key) implements Result {}

        record NotRead(String key) implements Result {}

        record Failed(String key, String reason) implements Result {}
    }

    public record Line(String key, String text) {

        public Line {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(text, "text");
        }
    }

    public List<Line> readAll(UUID operator, String language) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(language, "language");
        Map<String, String> merged = new java.util.TreeMap<>(valuesIn(shippedFile(language)));
        merged.putAll(valuesIn(overrideFile(language)));
        Map<String, String> seen = read.computeIfAbsent(operator, ignored -> new ConcurrentHashMap<>());
        List<Line> lines = new ArrayList<>(merged.size());
        for (Map.Entry<String, String> entry : merged.entrySet()) {
            seen.put(languageKey(language, entry.getKey()), entry.getValue());
            lines.add(new Line(entry.getKey(), entry.getValue()));
        }
        return List.copyOf(lines);
    }

    public int count(String language) {
        Objects.requireNonNull(language, "language");
        Set<String> keys = new LinkedHashSet<>(valuesIn(shippedFile(language)).keySet());
        keys.addAll(valuesIn(overrideFile(language)).keySet());
        return keys.size();
    }

    public Result read(UUID operator, String language, String key) {
        Objects.requireNonNull(operator, "operator");
        Optional<String> current = valueOf(language, key);
        if (current.isEmpty()) {
            return new Result.NoKey(key);
        }
        read.computeIfAbsent(operator, ignored -> new ConcurrentHashMap<>())
                .put(languageKey(language, key), current.get());
        return new Result.Read(key, current.get());
    }

    public Result write(UUID operator, String language, String key, String text) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(text, "text");
        Optional<String> current = valueOf(language, key);
        if (current.isEmpty()) {
            return new Result.NoKey(key);
        }
        String seen = read.getOrDefault(operator, Map.of()).get(languageKey(language, key));
        if (seen == null) {
            return new Result.NotRead(key);
        }
        if (!seen.equals(current.get())) {
            return new Result.ChangedUnderneath(key);
        }
        Set<String> allowed = tokensIn(current.get());
        Set<String> unknown = new LinkedHashSet<>(tokensIn(text));
        unknown.removeAll(allowed);
        unknown.removeAll(STYLE_TOKENS);
        if (!unknown.isEmpty()) {
            return new Result.UnknownTokens(key, unknown, allowed);
        }
        try {
            save(language, key, text);
        } catch (IOException unwritable) {
            return new Result.Failed(key, String.valueOf(unwritable.getMessage()));
        }
        read.computeIfAbsent(operator, ignored -> new ConcurrentHashMap<>()).put(languageKey(language, key), text);
        return new Result.Written(key, text);
    }

    private static final Set<String> STYLE_TOKENS =
            Set.of("body", "value", "accent", "subtext", "dim", "muted", "good", "warn", "bad", "info", "cta", "reset");

    public void forget(UUID operator) {
        Objects.requireNonNull(operator, "operator");
        read.remove(operator);
    }

    public Optional<String> valueOf(String language, String key) {
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(key, "key");
        Optional<String> override = valueIn(overrideFile(language), key);
        return override.isPresent() ? override : valueIn(shippedFile(language), key);
    }

    public static Set<String> tokensIn(String text) {
        Objects.requireNonNull(text, "text");
        Set<String> found = new LinkedHashSet<>();
        Matcher token = TOKEN.matcher(text);
        while (token.find()) {
            found.add(token.group(1));
        }
        return found;
    }

    public Path overrideFile(String language) {
        return messages.resolve(OVERRIDE).resolve("messages_" + language.toLowerCase(Locale.ROOT) + ".conf");
    }

    private Path shippedFile(String language) {
        return messages.resolve("messages_" + language.toLowerCase(Locale.ROOT) + ".conf");
    }

    private static Map<String, String> valuesIn(Path file) {
        if (!Files.isRegularFile(file)) {
            return Map.of();
        }
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            Map<String, String> found = new java.util.LinkedHashMap<>();
            gather(root, "", found);
            return found;
        } catch (ConfigurateException unreadable) {
            return Map.of();
        }
    }

    private static void gather(ConfigurationNode node, String prefix, Map<String, String> out) {
        if (node.isMap()) {
            for (Map.Entry<Object, ? extends ConfigurationNode> child :
                    node.childrenMap().entrySet()) {
                String key = String.valueOf(child.getKey());
                gather(child.getValue(), prefix.isEmpty() ? key : prefix + "." + key, out);
            }
            return;
        }
        if (!prefix.isEmpty() && !node.isList() && !node.virtual()) {
            out.put(prefix, String.valueOf(node.raw()));
        }
    }

    private static Optional<String> valueIn(Path file, String key) {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            ConfigurationNode found = root.node((Object[]) key.split("\\.", -1));
            return found.virtual() || found.empty() ? Optional.empty() : Optional.of(String.valueOf(found.raw()));
        } catch (ConfigurateException unreadable) {
            return Optional.empty();
        }
    }

    private void save(String language, String key, String text) throws IOException {
        Path file = overrideFile(language);
        Files.createDirectories(file.getParent());
        HoconConfigurationLoader loader =
                HoconConfigurationLoader.builder().path(file).build();
        CommentedConfigurationNode root = Files.isRegularFile(file) ? loader.load() : loader.createNode();
        root.node((Object[]) key.split("\\.", -1)).set(text);
        loader.save(root);
    }

    private static String languageKey(String language, String key) {
        return language.toLowerCase(Locale.ROOT) + "/" + key;
    }

    public List<String> languages() {
        List<String> found = new ArrayList<>();
        if (!Files.isDirectory(messages)) {
            return List.of();
        }
        try (var files = Files.list(messages)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                if (name.startsWith("messages_") && name.endsWith(".conf")) {
                    found.add(name.substring("messages_".length(), name.length() - ".conf".length()));
                }
            }
        } catch (IOException unreadable) {
            return List.of();
        }
        found.sort(String::compareTo);
        return List.copyOf(found);
    }
}
