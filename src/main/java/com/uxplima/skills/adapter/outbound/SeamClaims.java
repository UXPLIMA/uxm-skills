package com.uxplima.skills.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.skills.application.port.Claims;
import com.uxplima.skills.domain.BlockRef;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimWorld;

public final class SeamClaims implements Claims {

    public record Rates(double own, double others, double wilderness) {

        public Rates {
            require(own, "the own-claim rate");
            require(others, "the other-claim rate");
            require(wilderness, "the wilderness rate");
        }

        public static Rates neutral() {
            return new Rates(1.0d, 1.0d, 1.0d);
        }

        private static void require(double value, String what) {
            if (!Double.isFinite(value) || value < 0.0d) {
                throw new IllegalArgumentException(what + " must be a finite number at or above zero");
            }
        }
    }

    private final Server server;
    private final ClaimProvider provider;
    private final Supplier<Rates> rates;

    public SeamClaims(Server server, ClaimProvider provider, Supplier<Rates> rates) {
        this.server = Objects.requireNonNull(server, "server");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.rates = Objects.requireNonNull(rates, "rates");
    }

    @Override
    public double multiplierFor(UUID player, BlockRef block) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(block, "block");
        Rates figures = rates.get();
        if (!provider.active()) {
            return figures.wilderness();
        }
        World world = server.getWorld(block.world());
        if (world == null) {
            return figures.wilderness();
        }
        Optional<ClaimProvider.ClaimLookup> claim = provider.claimAt(ClaimWorld.of(world), block.x(), block.z());
        if (claim.isEmpty()) {
            return figures.wilderness();
        }
        ClaimProvider.ClaimLookup lookup = claim.get();
        return lookup.isOwner(player) || lookup.isTrusted(player) ? figures.own() : figures.others();
    }

    @Override
    public boolean mayUse(UUID player, BlockRef block) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(block, "block");
        if (!provider.active()) {
            return true;
        }
        World world = server.getWorld(block.world());
        if (world == null) {
            return true;
        }
        return provider.claimAt(ClaimWorld.of(world), block.x(), block.z())
                .map(claim -> !claim.isBanned(player) && (claim.isOwner(player) || claim.isTrusted(player)))
                .orElse(true);
    }

    @Override
    public boolean anyInstalled() {
        return provider.active();
    }
}
