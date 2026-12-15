package com.uxplima.skills.adapter.outbound.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.uxplima.skills.domain.Localised;
import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ContentLinesTest {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    @TempDir
    Path folder;

    @AfterEach
    void forgetTheLines() {
        ContentLines.use(Map.of());
    }

    private HoconConfig file(String text) throws IOException {
        Path file = Files.createTempFile(folder, "content", ".conf");
        Files.writeString(file, text);
        return HoconConfig.load(file);
    }

    @Test
    void aNameThatPointsAtALineReadsThatLineInEachLanguage() throws IOException {
        ContentLines.use(Map.of(
                Locale.ENGLISH,
                Map.of("content.skills.mining.display.name", "Mining"),
                TURKISH,
                Map.of("content.skills.mining.display.name", "Madencilik")));

        Localised name = Nodes.localised(
                file("name = \"@content.skills.mining.display.name\"").nodeAt("name"), "en", "");

        assertThat(name.in(TURKISH)).isEqualTo("Madencilik");
        assertThat(name.in(Locale.ENGLISH)).isEqualTo("Mining");
        assertThat(name.in(Locale.GERMAN)).as("a language no file writes").isEqualTo("Mining");
    }

    @Test
    void aLineNoFileHoldsStaysTheTextItIs() throws IOException {
        Localised name = Nodes.localised(file("name = \"@missing.line\"").nodeAt("name"), "en", "");

        assertThat(name.in(TURKISH)).isEqualTo("@missing.line");
    }

    @Test
    void aBlockPerLanguageStillReads() throws IOException {
        Localised name = Nodes.localised(
                file("name { en = \"Mining\", tr = \"Madencilik\" }").nodeAt("name"), "en", "");

        assertThat(name.in(TURKISH)).isEqualTo("Madencilik");
    }

    @Test
    void everyLineTheShippedContentNamesIsInEveryLanguage() throws IOException, URISyntaxException {
        Path shipped = Objects.requireNonNull(
                Path.of(Objects.requireNonNull(getClass().getResource("/config.conf"), "config.conf")
                                .toURI())
                        .getParent(),
                "resources");
        Pattern named = Pattern.compile("\"@([a-z0-9-]+(?:\\.[a-z0-9_-]+)+)\"");
        Set<String> keys = new TreeSet<>();
        try (Stream<Path> files = Files.walk(shipped)) {
            for (Path content : files.filter(each -> each.toString().endsWith(".conf"))
                    .filter(each -> !shipped.relativize(each).startsWith("messages"))
                    .toList()) {
                Matcher found = named.matcher(Files.readString(content));
                while (found.find()) {
                    keys.add(found.group(1));
                }
            }
        }
        assertThat(keys).contains("content.skills.mining.display.name", "content.abilities.vein-miner.display.name");
        for (String language : List.of("en", "tr", "de", "es", "fr", "pt", "ru")) {
            HoconConfig messages = HoconConfig.load(shipped.resolve("messages/messages_" + language + ".conf"));
            assertThat(keys)
                    .as("lines missing from messages_" + language)
                    .allSatisfy(key -> assertThat(
                                    messages.nodeAt((Object[]) key.split("\\.")).virtual())
                            .as(key)
                            .isFalse());
        }
    }
}
