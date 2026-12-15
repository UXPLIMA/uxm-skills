package com.uxplima.skills.adapter.inbound.gui;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.domain.Localised;
import com.uxplima.skills.domain.Numbers;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class SkillText {

    private final Messages messages;

    public SkillText(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public String of(Player viewer, Localised value) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(value, "value");
        return value.in(messages.localeOf(viewer));
    }

    public String word(Player viewer, Keys key) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        return Text.plain(messages.render(viewer, key));
    }

    public String word(Player viewer, String path, String fallback) {
        Objects.requireNonNull(viewer, "viewer");
        return Text.plain(messages.render(viewer, com.uxplima.uxmlib.text.message.MessageKey.of(path, fallback)));
    }

    public static String count(long value) {
        return com.uxplima.uxmlib.common.Numbers.grouped(value);
    }

    public static String rate(double value) {
        return Numbers.rate(value);
    }

    public static String time(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        if (duration.isZero() || duration.isNegative()) {
            return "";
        }
        long seconds = duration.toSeconds();
        return seconds < 60L ? seconds + "s" : (seconds / 60L) + "m " + (seconds % 60L) + "s";
    }

    public static String name(Enum<?> value) {
        Objects.requireNonNull(value, "value");
        return value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
