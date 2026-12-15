package com.uxplima.skills.adapter.outbound.content;

import java.util.Objects;

import com.uxplima.skills.domain.LevelSeries;
import org.spongepowered.configurate.ConfigurationNode;

public final class Settings {

    private Settings() {}

    public static LevelSeries curve(ConfigurationNode node) {
        Objects.requireNonNull(node, "node");
        return SeriesReader.read(node, ContentFiles.shippedCurve());
    }
}
