package com.uxplima.skills.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.skills.adapter.outbound.PluginSettings;
import com.uxplima.skills.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthLines;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmskills", description = "Manage player skills")
public final class AdminCommand {

    public static final String KEY = "uxmskills";

    private static final String CONFIRM = "confirm";

    private static final String LANGUAGE = "uxmskills.language";

    private final PluginSettings settings;
    private final Messages messages;
    private final LanguageChoices choices;
    private final String version;
    private final AdminActions operations;

    private final java.util.function.Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health;

    private final com.uxplima.uxmlib.scheduler.Scheduler scheduler;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            LanguageChoices choices,
            String version,
            AdminActions operations,
            java.util.function.Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health,
            com.uxplima.uxmlib.scheduler.Scheduler scheduler) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.version = Objects.requireNonNull(version, "version");
        this.operations = Objects.requireNonNull(operations, "operations");
        this.health = Objects.requireNonNull(health, "health");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @FromConfig(value = "curves", fallbackName = "curves", description = "Show what each experience curve costs")
    @Permission("uxmskills.admin.reload")
    public void curves(Sender sender) {
        operations.printCurves(sender);
    }

    @FromConfig(value = "give", fallbackName = "give", description = "Give a player experience")
    @Permission("uxmskills.admin.experience")
    public void give(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill,
            @Arg("amount") long amount) {
        operations.give(sender, player, skill, amount);
    }

    @FromConfig(value = "take", fallbackName = "take", description = "Take experience from a player")
    @Permission("uxmskills.admin.experience")
    public void take(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill,
            @Arg("amount") long amount) {
        operations.take(sender, player, skill, amount);
    }

    @FromConfig(value = "set", fallbackName = "set", description = "Set a player's experience")
    @Permission("uxmskills.admin.experience")
    public void set(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill,
            @Arg("amount") long amount) {
        operations.set(sender, player, skill, amount);
    }

    @FromConfig(value = "setlevel", fallbackName = "setlevel", description = "Set a player's level")
    @Permission("uxmskills.admin.experience")
    public void setLevel(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill,
            @Arg("level") int level) {
        operations.setLevel(sender, player, skill, level);
    }

    @FromConfig(
            value = "addlevel",
            fallbackName = "addlevel",
            description = "Add levels to a player, or take some away")
    @Permission("uxmskills.admin.experience")
    public void addLevel(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill,
            @Arg("levels") int levels) {
        operations.addLevels(sender, player, skill, levels);
    }

    @FromConfig(value = "reset", fallbackName = "reset", description = "Reset one skill of a player")
    @Permission("uxmskills.admin.reset")
    public void reset(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill) {
        operations.resetSkill(sender, player, skill);
    }

    @FromConfig(value = "resetall", fallbackName = "resetall", description = "Reset every skill of a player")
    @Permission("uxmskills.admin.reset")
    public void resetAll(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player) {
        operations.resetAll(sender, player);
    }

    @FromConfig(value = "wipe", fallbackName = "wipe", description = "Reset every skill of every player")
    @Permission("uxmskills.admin.wipe")
    public void wipe(Sender sender, @Arg("confirm") String confirm) {
        if (!CONFIRM.equalsIgnoreCase(confirm.trim())) {
            operations.warnAboutWipe(sender, CONFIRM);
            return;
        }
        operations.wipe(sender);
    }

    @FromConfig(value = "boost", fallbackName = "boost", description = "Give a player a boost")
    @Permission("uxmskills.admin.boost")
    public void boost(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("multiplier") double multiplier,
            @Arg("minutes") int minutes) {
        operations.boost(sender, player, multiplier, minutes);
    }

    @FromConfig(value = "boostall", fallbackName = "boostall", description = "Give the whole server a boost")
    @Permission("uxmskills.admin.boost")
    public void boostAll(Sender sender, @Arg("multiplier") double multiplier, @Arg("minutes") int minutes) {
        operations.boostServer(sender, multiplier, minutes);
    }

    @FromConfig(value = "boostoff", fallbackName = "boostoff", description = "Stop every boost")
    @Permission("uxmskills.admin.boost")
    public void boostOff(Sender sender) {
        operations.clearBoosts(sender);
    }

    @FromConfig(value = "backup", fallbackName = "backup", description = "Make a backup now")
    @Permission("uxmskills.admin.backup")
    public void backup(Sender sender) {
        operations.backup(sender);
    }

    @FromConfig(value = "restore", fallbackName = "restore", description = "Restore a backup")
    @Permission("uxmskills.admin.backup")
    public void restore(Sender sender, @Arg("file") String file) {
        operations.restore(sender, file);
    }

    @FromConfig(value = "inspect", fallbackName = "inspect", description = "Show a player's skills")
    @Permission("uxmskills.admin.inspect")
    public void inspect(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player) {
        operations.inspect(sender, player);
    }

    @FromConfig(value = "diagnose", fallbackName = "diagnose", description = "Write a diagnostic report to a file")
    @Permission("uxmskills.admin.diagnose")
    public void diagnose(Sender sender) {
        operations.diagnose(sender);
    }

    @FromConfig(value = "import", fallbackName = "import", description = "Import skills from another plugin")
    @Permission("uxmskills.admin.import")
    public void importFrom(Sender sender, @Arg("folder") String folder) {
        operations.importFrom(sender, folder);
    }

    @FromConfig(value = "statgive", fallbackName = "statgive", description = "Add a modifier to a player's stat")
    @Permission("uxmskills.admin.stats")
    public void statGive(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("stat") @SuggestUsing(StatSuggestions.KEY) String stat,
            @Arg("name") String name,
            @Arg("amount") double amount,
            @Arg("minutes") int minutes) {
        operations.addModifier(sender, player, stat, name, amount, minutes);
    }

    @FromConfig(value = "stattake", fallbackName = "stattake", description = "Remove a modifier from a player's stat")
    @Permission("uxmskills.admin.stats")
    public void statTake(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("stat") @SuggestUsing(StatSuggestions.KEY) String stat,
            @Arg("name") String name) {
        operations.removeModifier(sender, player, stat, name);
    }

    @FromConfig(
            value = "markitem",
            fallbackName = "markitem",
            description = "Make the item in your hand multiply experience")
    @Permission("uxmskills.admin.boost")
    @PlayerOnly
    public void markItem(Sender sender, @Arg("multiplier") double multiplier) {
        operations.markHeldItem(sender, multiplier);
    }

    @FromConfig(
            value = "markitemskill",
            fallbackName = "markitem skill",
            description = "Make the item in your hand multiply one skill's experience")
    @Permission("uxmskills.admin.boost")
    @PlayerOnly
    public void markItemSkill(
            Sender sender,
            @Arg("skill") @SuggestUsing(SkillSuggestions.KEY) String skill,
            @Arg("multiplier") double multiplier) {
        operations.markHeldItemSkill(sender, skill, multiplier);
    }

    @FromConfig(
            value = "markitemstat",
            fallbackName = "markitem stat",
            description = "Make the item in your hand change a stat")
    @Permission("uxmskills.admin.boost")
    @PlayerOnly
    public void markItemStat(
            Sender sender, @Arg("stat") @SuggestUsing(StatSuggestions.KEY) String stat, @Arg("amount") double amount) {
        operations.markHeldItemStat(sender, stat, amount);
    }

    @FromConfig(value = "recalculate", fallbackName = "recalculate", description = "Recalculate every stored level")
    @Permission("uxmskills.admin.reload")
    public void recalculate(Sender sender) {
        operations.recalculate(sender);
    }

    @Subcommand("")
    @Permission("uxmskills.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Reload every file")
    @Permission("uxmskills.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        operations.reloadContent();
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Check the plugin and list any problem")
    @Permission("uxmskills.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        HealthLines lines = new HealthLines(messages, Keys.DOCTOR_CHECKS);
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.component("check", lines.name(sender.bukkit(), entry)),
                    Text.component("said", lines.said(sender.bukkit(), entry)));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Show the plugin version")
    @Permission("uxmskills.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @Permission(LANGUAGE)
    @FromConfig(value = "lang", fallbackName = "lang", description = "Choose the language you read")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = player(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", available(player)));
    }

    @Permission(LANGUAGE)
    @FromConfig(value = "lang set", fallbackName = "lang set", description = "Choose the language you read")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", available(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        choices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @Permission(LANGUAGE)
    @FromConfig(value = "lang reset", fallbackName = "lang reset", description = "Go back to your game's language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        choices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang set-player",
            fallbackName = "lang set-player",
            description = "Set another player's language")
    @Permission("uxmskills.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang reset-player",
            fallbackName = "lang reset-player",
            description = "Clear another player's language choice")
    @Permission("uxmskills.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, choices, () -> settings.current().language().forcedLocale());
    }

    private Component available(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                choices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = settings.current().language().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
