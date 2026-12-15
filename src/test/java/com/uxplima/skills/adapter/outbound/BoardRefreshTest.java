package com.uxplima.skills.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BoardRefreshTest {

    @Test
    void anOldMillisecondRefreshIsCarriedOverInSeconds(@TempDir Path data) throws IOException {
        Path file = data.resolve("config.conf");
        Files.writeString(file, "leaderboard {\n  size = 50\n  refresh-ms = 30000\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        HoconConfig upgraded = HoconConfig.load(file);
        assertThat(upgraded.getLong("leaderboard.refresh-seconds", -1L)).isEqualTo(30L);
        assertThat(upgraded.nodeAt("leaderboard", "refresh-ms").virtual()).isTrue();
        assertThat(upgraded.getInt("leaderboard.size", -1))
                .as("the operator's other values stay")
                .isEqualTo(50);
    }

    @Test
    void aFileThatAlreadySaysSecondsIsLeftAlone(@TempDir Path data) throws IOException {
        Path file = data.resolve("config.conf");
        Files.writeString(file, "leaderboard {\n  refresh-seconds = 45\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        assertThat(HoconConfig.load(file).getLong("leaderboard.refresh-seconds", -1L))
                .isEqualTo(45L);
    }

    @Test
    void lessThanASecondRoundsUpToOne() {
        assertThat(PluginSettings.secondsOf(500L)).isEqualTo(1L);
        assertThat(PluginSettings.secondsOf(120_000L)).isEqualTo(120L);
    }
}
