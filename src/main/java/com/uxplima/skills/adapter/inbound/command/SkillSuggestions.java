package com.uxplima.skills.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.skills.application.port.RulesSource;
import com.uxplima.skills.domain.Skill;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class SkillSuggestions implements SuggestionSource {

    public static final String KEY = "skills";

    private final RulesSource rules;

    public SkillSuggestions(RulesSource rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String written = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Skill skill : rules.catalogue().enabledSkills()) {
            String name = skill.id().value();
            if (name.startsWith(written)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    }
}
