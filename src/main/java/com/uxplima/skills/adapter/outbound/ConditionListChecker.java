package com.uxplima.skills.adapter.outbound;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.skills.adapter.outbound.economy.RequirementLines;
import com.uxplima.skills.application.port.Conditions;
import com.uxplima.uxmlib.condition.Condition;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.content.Operands;

public final class ConditionListChecker implements Conditions {

    private final Server server;
    private final Wallet wallet;
    private final ItemStore items;

    private final Map<String, Condition> parsed = new ConcurrentHashMap<>();

    public ConditionListChecker(Server server, Wallet wallet, ItemStore items) {
        this.server = Objects.requireNonNull(server, "server");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.items = Objects.requireNonNull(items, "items");
    }

    @Override
    public boolean pass(UUID player, List<String> conditions) {
        Objects.requireNonNull(conditions, "conditions");
        return conditions.isEmpty() || firstFailure(player, conditions).isEmpty();
    }

    @Override
    public Optional<String> firstFailure(UUID player, List<String> conditions) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(conditions, "conditions");
        if (conditions.isEmpty()) {
            return Optional.empty();
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return Optional.of(conditions.get(0));
        }
        ConditionRequest request = ConditionRequest.builder(Operands.standard())
                .player(online)
                .wallet(wallet)
                .itemStore(items)
                .build();
        for (String written : conditions) {
            if (!condition(written).test(request)) {
                return Optional.of(written);
            }
        }
        return Optional.empty();
    }

    private Condition condition(String written) {
        return parsed.computeIfAbsent(written, ConditionListChecker::parse);
    }

    static Condition parse(String written) {
        try {
            return RequirementLines.read(written);
        } catch (RuntimeException unreadable) {
            return request -> false;
        }
    }

    public int cached() {
        return parsed.size();
    }
}
