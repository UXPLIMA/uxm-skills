package com.uxplima.skills.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OperatorListsTest {

    @Test
    void aCategoryTheOperatorRemovedStaysRemoved(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "categories {\n  gems = [ \"DIAMOND_ORE\" ]\n}\n");

        assertThat(PluginSettings.bringUpToDate(file, getClass().getClassLoader()))
                .isTrue();

        HoconConfig merged = HoconConfig.load(file);
        assertThat(merged.nodeAt("categories").childrenMap().keySet())
                .as("the shipped entries the operator removed are not put back")
                .containsExactly("gems");
        assertThat(merged.nodeAt("experience", "global-multiplier").virtual())
                .as("a key the operator never had is still added")
                .isFalse();
    }

    @Test
    void aFileWithoutTheSectionGetsTheShippedEntries(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "death {\n  enabled = false\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        assertThat(HoconConfig.load(file).nodeAt("categories").childrenMap()).containsKey("ores");
    }
}
