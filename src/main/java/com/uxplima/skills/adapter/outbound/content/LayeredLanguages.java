package com.uxplima.skills.adapter.outbound.content;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import com.uxplima.uxmlib.text.language.LanguageFiles;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.MessageCatalogLoader;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class LayeredLanguages {

    public static final String OVERRIDES = "overrides";

    private final MessageCatalog catalog;

    private final Map<Locale, Map<String, String>> entries;

    private final List<String> problems;

    private LayeredLanguages(MessageCatalog catalog, Map<Locale, Map<String, String>> entries, List<String> problems) {
        this.catalog = catalog;
        this.entries = entries;
        this.problems = problems;
    }

    public static LayeredLanguages load(Path folder, Locale defaultLocale) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(defaultLocale, "defaultLocale");
        return layered(Languages.load(folder, defaultLocale), folder, defaultLocale, locale -> null);
    }

    public static LayeredLanguages load(Path folder, Locale defaultLocale, ClassLoader loader, String directory) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(defaultLocale, "defaultLocale");
        Objects.requireNonNull(loader, "loader");
        Objects.requireNonNull(directory, "directory");
        return layered(
                Languages.load(folder, defaultLocale, loader, directory),
                folder,
                defaultLocale,
                locale -> loader.getResource(directory + "/" + LanguageFiles.nameOf(locale)));
    }

    private static LayeredLanguages layered(
            Languages shipped, Path folder, Locale defaultLocale, Function<Locale, @Nullable URL> carried) {
        List<String> problems = new ArrayList<>(shipped.problems());
        Map<Locale, Path> files = filesIn(folder, problems);
        Map<Locale, Path> overrides = filesIn(folder.resolve(OVERRIDES), problems);
        if (overrides.isEmpty()) {
            return new LayeredLanguages(shipped.catalog(), shipped.entries(), List.copyOf(problems));
        }
        return merged(files, overrides, carried, defaultLocale, problems);
    }

    private static LayeredLanguages merged(
            Map<Locale, Path> files,
            Map<Locale, Path> overrides,
            Function<Locale, @Nullable URL> carried,
            Locale defaultLocale,
            List<String> problems) {
        Map<Locale, ConfigurationNode> trees = new LinkedHashMap<>();
        Set<Locale> every = new java.util.LinkedHashSet<>(files.keySet());
        every.addAll(overrides.keySet());
        for (Locale locale : every) {
            ConfigurationNode base = under(files.get(locale), carried.apply(locale), problems);
            layer(locale, base, overrides.get(locale), trees, problems);
        }
        Map<Locale, Map<String, String>> entries = new LinkedHashMap<>();
        for (Map.Entry<Locale, ConfigurationNode> tree : trees.entrySet()) {
            entries.put(tree.getKey(), flatten(tree.getValue()));
        }
        return new LayeredLanguages(
                MessageCatalogLoader.fromNodes(trees, defaultLocale), Map.copyOf(entries), List.copyOf(problems));
    }

    private static @Nullable ConfigurationNode under(
            @Nullable Path written, @Nullable URL carried, List<String> problems) {
        ConfigurationNode file = written == null ? null : parse(written, problems);
        ConfigurationNode jar = carried == null ? null : parse(carried, problems);
        if (file == null || jar == null) {
            return file == null ? jar : file;
        }
        return file.mergeFrom(jar);
    }

    private static void layer(
            Locale locale,
            @Nullable ConfigurationNode base,
            @Nullable Path override,
            Map<Locale, ConfigurationNode> trees,
            List<String> problems) {
        ConfigurationNode top = override == null ? null : parse(override, problems);
        if (top == null) {
            if (base != null) {
                trees.put(locale, base);
            }
            return;
        }
        trees.put(locale, base == null ? top : top.mergeFrom(base));
    }

    private static ConfigurationNode parse(URL resource, List<String> problems) {
        try {
            return HoconConfigurationLoader.builder().url(resource).build().load();
        } catch (ConfigurateException unreadable) {
            problems.add(resource + " cannot be read, so its wording falls back: "
                    + String.valueOf(unreadable.getMessage()));
            return HoconConfigurationLoader.builder().build().createNode();
        }
    }

    private static ConfigurationNode parse(Path file, List<String> problems) {
        try {
            return HoconConfigurationLoader.builder().path(file).build().load();
        } catch (ConfigurateException unreadable) {
            problems.add(file.getFileName() + " cannot be read, so its wording falls back: "
                    + String.valueOf(unreadable.getMessage()));
            return HoconConfigurationLoader.builder().build().createNode();
        }
    }

    private static Map<Locale, Path> filesIn(Path folder, List<String> problems) {
        if (!Files.isDirectory(folder)) {
            return Map.of();
        }
        try {
            return LanguageFiles.in(folder);
        } catch (IOException unreadable) {
            problems.add(folder + " cannot be listed, so no file in it was read: " + unreadable.getMessage());
            return Map.of();
        }
    }

    private static Map<String, String> flatten(ConfigurationNode node) {
        Map<String, String> flat = new LinkedHashMap<>();
        collect(node, "", flat);
        return Map.copyOf(flat);
    }

    private static void collect(ConfigurationNode node, String path, Map<String, String> into) {
        if (node.isMap()) {
            for (Map.Entry<Object, ? extends ConfigurationNode> child :
                    node.childrenMap().entrySet()) {
                String below = path.isEmpty() ? String.valueOf(child.getKey()) : path + "." + child.getKey();
                collect(child.getValue(), below, into);
            }
            return;
        }
        String template = node.getString();
        if (template != null && !path.isEmpty()) {
            into.put(path, template);
        }
    }

    public MessageCatalog catalog() {
        return catalog;
    }

    public Map<Locale, Map<String, String>> entries() {
        return entries;
    }

    public Set<Locale> locales() {
        return entries.keySet();
    }

    public List<String> problems() {
        return problems;
    }
}
