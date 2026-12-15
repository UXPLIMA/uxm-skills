package com.uxplima.skills.adapter.inbound.command;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.command.Cmd;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class SkillShortcuts {

    public static final String KEY = "shortcuts";

    private static final String USE = "uxmskills.use";

    private final ConfiguredCommands commands;
    private final RulesSource rules;
    private final SkillWindows windows;
    private final Messages messages;
    private final Log log;

    public SkillShortcuts(
            ConfiguredCommands commands, RulesSource rules, SkillWindows windows, Messages messages, Log log) {
        this.commands = Objects.requireNonNull(commands, "commands");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.log = Objects.requireNonNull(log, "log");
    }

    public record Shortcut(
            String label, List<String> aliases, String description, LiteralCommandNode<CommandSourceStack> node) {

        public Shortcut {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(node, "node");
            aliases = List.copyOf(Objects.requireNonNull(aliases, "aliases"));
        }
    }

    public List<Shortcut> shortcuts() {
        if (!commands.isEnabled(KEY, KEY)) {
            return List.of();
        }
        List<Shortcut> built = new ArrayList<>();
        Set<String> taken = new LinkedHashSet<>();
        for (Skill skill : rules.catalogue().enabledSkills()) {
            shortcutOf(skill, taken).ifPresent(built::add);
        }
        return List.copyOf(built);
    }

    private Optional<Shortcut> shortcutOf(Skill skill, Set<String> taken) {
        String id = skill.id().value();
        if (!commands.isBranchEnabled(KEY, id)) {
            return Optional.empty();
        }
        ConfiguredCommands.Entry entry = commands.entryOf(ConfiguredCommands.branchKey(KEY, id), id);
        List<String> labels = new ArrayList<>();
        labels.add(entry.name());
        labels.addAll(entry.aliases());
        for (String label : labels) {
            if (taken.contains(label.toLowerCase(Locale.ROOT))) {
                log.warn(
                        "Two skill shortcuts answer to '{}', so the one for '{}' was not registered. "
                                + "Rename one of them in commands.conf.",
                        label,
                        id);
                return Optional.empty();
            }
        }
        for (String label : labels) {
            taken.add(label.toLowerCase(Locale.ROOT));
        }
        return Optional.of(
                new Shortcut(entry.name(), entry.aliases(), descriptionOf(skill), nodeOf(entry.name(), skill.id())));
    }

    private LiteralCommandNode<CommandSourceStack> nodeOf(String label, SkillId skill) {
        return Cmd.literal(label)
                .requires(Gate.visibility(USE))
                .executes(context -> open(Sender.of(context.getSource()), skill))
                .build();
    }

    private int open(Sender sender, SkillId skill) {
        Optional<Player> typed = sender.player();
        if (typed.isEmpty()) {
            messages.send(sender.bukkit(), Keys.COMMAND_PLAYER_ONLY);
            return Cmd.OK;
        }
        Player player = typed.get();
        if (!player.hasPermission(USE)) {
            messages.send(player, Keys.COMMAND_NO_PERMISSION);
            return Cmd.OK;
        }
        Optional<Skill> found = rules.catalogue().skill(skill).filter(Skill::enabled);
        if (found.isEmpty()) {
            messages.send(player, Keys.UNKNOWN_SKILL, Text.placeholder("input", skill.value()));
            return Cmd.OK;
        }
        windows.open(player, found.get());
        return Cmd.OK;
    }

    private static String descriptionOf(Skill skill) {
        String written = skill.display().description().fallback();
        return written.isBlank() ? skill.display().name().fallback() : written;
    }
}
