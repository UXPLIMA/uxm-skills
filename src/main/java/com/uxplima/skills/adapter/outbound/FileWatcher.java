package com.uxplima.skills.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

public final class FileWatcher {

    private record Stamp(long modifiedAt, long size) {}

    private final List<Path> roots;
    private final Runnable onChange;

    private Map<Path, Stamp> seen = Map.of();

    public FileWatcher(List<Path> roots, Runnable onChange) {
        this.roots = List.copyOf(Objects.requireNonNull(roots, "roots"));
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        this.seen = read();
    }

    public void look() {
        Map<Path, Stamp> now = read();
        if (now.equals(seen)) {
            return;
        }
        seen = now;
        onChange.run();
    }

    public int watching() {
        return seen.size();
    }

    private Map<Path, Stamp> read() {
        Map<Path, Stamp> found = new HashMap<>();
        for (Path root : roots) {
            if (Files.isRegularFile(root)) {
                stamp(root).ifPresent(stamp -> found.put(root, stamp));
                continue;
            }
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> files = Files.list(root)) {
                for (Path file : files.filter(Files::isRegularFile).toList()) {
                    stamp(file).ifPresent(stamp -> found.put(file, stamp));
                }
            } catch (IOException unreadable) {
                found.remove(root);
            }
        }
        return Map.copyOf(found);
    }

    private static java.util.Optional<Stamp> stamp(Path file) {
        try {
            return java.util.Optional.of(
                    new Stamp(Files.getLastModifiedTime(file).toMillis(), Files.size(file)));
        } catch (IOException unreadable) {
            return java.util.Optional.empty();
        }
    }
}
