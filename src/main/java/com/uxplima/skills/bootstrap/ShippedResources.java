package com.uxplima.skills.bootstrap;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

final class ShippedResources {

    private static final String SUFFIX = ".conf";

    private ShippedResources() {}

    static List<String> namesIn(ClassLoader classLoader, String folder) {
        Objects.requireNonNull(classLoader, "classLoader");
        Objects.requireNonNull(folder, "folder");
        URL found = classLoader.getResource(folder);
        if (found == null) {
            return List.of();
        }
        if ("jar".equals(found.getProtocol())) {
            return fromJar(found, folder);
        }
        return fromDirectory(found);
    }

    private static List<String> fromJar(URL folder, String inside) {
        String path = folder.getPath();
        int separator = path.indexOf('!');
        if (separator < 0) {
            return List.of();
        }
        String jarPath = path.substring(0, separator);
        try (JarFile jar = new JarFile(Paths.get(java.net.URI.create(jarPath)).toFile())) {
            List<String> names = new ArrayList<>();
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.startsWith(inside + "/") && name.endsWith(SUFFIX)) {
                    String file = name.substring(inside.length() + 1);
                    if (file.indexOf('/') < 0) {
                        names.add(file);
                    }
                }
            }
            names.sort(String::compareTo);
            return List.copyOf(names);
        } catch (IOException | IllegalArgumentException unreadable) {
            return List.of();
        }
    }

    private static List<String> fromDirectory(URL folder) {
        try {
            Path directory = Paths.get(folder.toURI());
            if (!Files.isDirectory(directory)) {
                return List.of();
            }
            try (Stream<Path> entries = Files.list(directory)) {
                return entries.filter(Files::isRegularFile)
                        .map(path -> path.getFileName().toString())
                        .filter(name -> name.endsWith(SUFFIX))
                        .sorted()
                        .toList();
            }
        } catch (URISyntaxException | IOException unreadable) {
            return List.of();
        }
    }
}
