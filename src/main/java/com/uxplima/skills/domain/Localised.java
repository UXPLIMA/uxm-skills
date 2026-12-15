package com.uxplima.skills.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Localised {

    private final Map<String, String> byLanguage;
    private final String fallback;

    private Localised(Map<String, String> byLanguage, String fallback) {
        this.byLanguage = byLanguage;
        this.fallback = fallback;
    }

    public static Localised of(String value) {
        Objects.requireNonNull(value, "value");
        return new Localised(Map.of(), value);
    }

    public static Localised of(Map<String, String> values, String fallbackLanguage) {
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(fallbackLanguage, "fallbackLanguage");
        if (values.isEmpty()) {
            throw new IllegalArgumentException("a localised value must hold at least one language");
        }
        Map<String, String> normalised = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            normalised.put(tagOf(entry.getKey()), entry.getValue());
        }
        String fallback = normalised.get(tagOf(fallbackLanguage));
        if (fallback == null) {
            fallback = normalised.values().iterator().next();
        }
        return new Localised(Map.copyOf(normalised), fallback);
    }

    public String in(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        String exact = byLanguage.get(locale.toLanguageTag().toLowerCase(Locale.ROOT));
        if (exact != null) {
            return exact;
        }
        String language = byLanguage.get(locale.getLanguage().toLowerCase(Locale.ROOT));
        return language == null ? fallback : language;
    }

    public String fallback() {
        return fallback;
    }

    public Set<String> languages() {
        return byLanguage.keySet();
    }

    public boolean isPerLanguage() {
        return !byLanguage.isEmpty();
    }

    private static String tagOf(String key) {
        return key.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Localised text && byLanguage.equals(text.byLanguage) && fallback.equals(text.fallback);
    }

    @Override
    public int hashCode() {
        return 31 * byLanguage.hashCode() + fallback.hashCode();
    }

    @Override
    public String toString() {
        return fallback;
    }
}
