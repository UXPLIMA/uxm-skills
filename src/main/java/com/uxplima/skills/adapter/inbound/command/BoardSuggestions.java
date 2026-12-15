package com.uxplima.skills.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class BoardSuggestions implements SuggestionSource {

    public static final String BOARD = "skills-board";

    public static final String PERIOD = "skills-period";

    private final Supplier<List<String>> words;

    public BoardSuggestions(Supplier<List<String>> words) {
        this.words = Objects.requireNonNull(words, "words");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String word : words.get()) {
            if (word.startsWith(typed)) {
                builder.suggest(word);
            }
        }
        return builder.buildFuture();
    }
}
