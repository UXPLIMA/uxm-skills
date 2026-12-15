package com.uxplima.skills.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Stat;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class StatSuggestions implements SuggestionSource {

    public static final String KEY = "stats";

    private final RulesSource rules;

    public StatSuggestions(RulesSource rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String written = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Stat stat : rules.catalogue().enabledStats()) {
            String name = stat.id().value();
            if (name.startsWith(written)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    }
}
