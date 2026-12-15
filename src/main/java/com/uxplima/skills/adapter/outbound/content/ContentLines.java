package com.uxplima.skills.adapter.outbound.content;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.skills.domain.Localised;

public final class ContentLines {

    private static volatile Map<Locale, Map<String, String>> lines = Map.of();

    private ContentLines() {}

    public static void use(Map<Locale, Map<String, String>> entries) {
        Objects.requireNonNull(entries, "entries");
        Map<Locale, Map<String, String>> copy = new LinkedHashMap<>();
        entries.forEach((locale, written) -> copy.put(locale, Map.copyOf(written)));
        lines = Map.copyOf(copy);
    }

    static Optional<Localised> named(String written, String fallbackLanguage) {
        if (!written.startsWith("@") || written.length() < 2) {
            return Optional.empty();
        }
        String path = written.substring(1);
        Map<String, String> byLanguage = new LinkedHashMap<>();
        lines.forEach((locale, entries) -> {
            String line = entries.get(path);
            if (line != null) {
                byLanguage.put(locale.toLanguageTag(), line);
            }
        });
        return byLanguage.isEmpty() ? Optional.empty() : Optional.of(Localised.of(byLanguage, fallbackLanguage));
    }
}
