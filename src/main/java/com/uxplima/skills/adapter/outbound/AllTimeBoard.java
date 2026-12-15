package com.uxplima.skills.adapter.outbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.skills.adapter.outbound.store.CachedLeaderboard;
import com.uxplima.skills.application.port.Leaderboard;
import com.uxplima.skills.domain.SkillId;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;

public final class AllTimeBoard implements Snapshot {

    private final CachedLeaderboard cached;
    private final Leaderboard.Board board;
    private final Optional<SkillId> skill;

    public AllTimeBoard(CachedLeaderboard cached, Leaderboard.Board board, Optional<SkillId> skill) {
        this.cached = Objects.requireNonNull(cached, "cached");
        this.board = Objects.requireNonNull(board, "board");
        this.skill = Objects.requireNonNull(skill, "skill");
    }

    @Override
    public List<Ranked> top(int limit) {
        return cached.top(board, skill, limit).stream()
                .map(standing -> new Ranked(
                        standing.player(), standing.name().isEmpty() ? null : standing.name(), standing.level()))
                .toList();
    }

    @Override
    public Map<Long, Integer> countByScore() {
        Map<Long, Integer> counted = new HashMap<>();
        for (Leaderboard.Standing standing : cached.top(board, skill, cached.size())) {
            counted.merge((long) standing.level(), 1, Integer::sum);
        }
        return counted;
    }

    @Override
    public OptionalLong scoreOf(UUID player) {
        OptionalInt position = cached.positionOf(player, board, skill);
        if (position.isEmpty()) {
            return OptionalLong.empty();
        }
        List<Leaderboard.Standing> top = cached.top(board, skill, position.getAsInt());
        return top.size() < position.getAsInt()
                ? OptionalLong.empty()
                : OptionalLong.of(top.get(position.getAsInt() - 1).level());
    }
}
