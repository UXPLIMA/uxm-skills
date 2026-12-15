package com.uxplima.skills.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.skills.application.port.Actions;
import com.uxplima.skills.domain.Localised;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class ActionListRunner implements Actions {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Wallet wallet;
    private final ItemStore items;
    private final Styler styler;

    public ActionListRunner(
            Server server, Scheduler scheduler, Messages messages, Wallet wallet, ItemStore items, Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.items = Objects.requireNonNull(items, "items");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void run(UUID player, List<String> lines, Map<String, ?> values) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(values, "values");
        if (lines.isEmpty()) {
            return;
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return;
        }
        scheduler.entity(online, () -> {
            if (!online.isOnline()) {
                return;
            }
            Optional<List<String>> filled = fill(lines, values, messages.localeOf(online), online.getName());
            if (filled.isEmpty()) {
                server.getLogger()
                        .warning(online.getName() + " is not a name an account can have, so a list that names the"
                                + " player did not run: " + lines);
                return;
            }
            ActionList parsed;
            try {
                parsed = ActionList.parse(filled.get());
            } catch (IllegalArgumentException unreadable) {
                server.getLogger()
                        .warning("A line of this list cannot be read, so none of it ran: " + unreadable.getMessage());
                return;
            }
            ActionContext context = contextFor(online, values);
            if (!parsed.affordable(context)) {
                return;
            }
            try {
                parsed.run(context);
            } catch (ActionCostException unaffordable) {
                server.getLogger().fine("A cost could not be paid after it was checked: " + unaffordable.getMessage());
            }
        });
    }

    private static final String COLOUR_OF_A_LEVEL = "level";

    static TagResolver[] resolvers(Map<String, ?> values, Locale locale, String playerName) {
        List<TagResolver> resolvers = new ArrayList<>(values.size() + 1);
        values.forEach((name, value) -> {
            if (!COLOUR_OF_A_LEVEL.equals(name)) {
                resolvers.add(Text.placeholder(name, text(value, locale)));
            }
        });
        resolvers.add(Text.placeholder("player", playerName));
        return resolvers.toArray(new TagResolver[0]);
    }

    static Optional<List<String>> fill(List<String> lines, Map<String, ?> values, Locale locale, String playerName) {
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(playerName, "playerName");
        List<String> written = new ArrayList<>(lines.size());
        for (String line : lines) {
            String filled = line;
            for (Map.Entry<String, ?> value : values.entrySet()) {
                filled = filled.replace("{" + value.getKey() + "}", text(value.getValue(), locale));
            }
            Optional<String> named = NameFill.into(filled, playerName);
            if (named.isEmpty()) {
                return Optional.empty();
            }
            written.add(named.get());
        }
        return Optional.of(List.copyOf(written));
    }

    private static String text(Object value, Locale locale) {
        return value instanceof Localised localised ? localised.in(locale) : String.valueOf(value);
    }

    private ActionContext contextFor(Player player, Map<String, ?> values) {
        TagResolver[] resolvers = resolvers(values, messages.localeOf(player), player.getName());
        return ActionContext.builder(Operands.standard())
                .player(player)
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .words(path -> MiniMessage.miniMessage()
                        .serialize(messages.render(player, MessageKey.of(path, path), resolvers)))
                .perReader(
                        (each, path) -> MiniMessage.miniMessage()
                                .serialize(messages.render(each, MessageKey.of(path, path), resolvers)),
                        (each, line) -> styler.tokens(line, messages.localeOf(each)))
                .target(player)
                .wallet(wallet)
                .itemStore(items)
                .later(takesTheBarDown(player))
                .broadcast(Audience.audience(server.getOnlinePlayers()))
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .playerSink(line -> server.dispatchCommand(player, line))
                .barShown((reader, bar) -> {})
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
