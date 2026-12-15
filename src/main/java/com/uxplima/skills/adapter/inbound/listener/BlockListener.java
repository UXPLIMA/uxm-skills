package com.uxplima.skills.adapter.inbound.listener;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.world.StructureGrowEvent;

import com.uxplima.skills.adapter.inbound.Awards;
import com.uxplima.skills.application.LedgerMaintenance;
import com.uxplima.skills.application.port.WorldMarks;
import com.uxplima.skills.domain.BlockRef;
import com.uxplima.skills.domain.antifarm.AntiFarm;
import com.uxplima.skills.domain.source.Occurrence;
import com.uxplima.skills.domain.source.SourceCatalogue;
import com.uxplima.skills.domain.source.SourceType;
import com.uxplima.skills.domain.source.XpSource;
import com.uxplima.uxmlib.content.ContentNames;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BlockListener implements Listener {

    private static final Duration ONE_TICK = Duration.ofMillis(50L);

    private static final int SUPPORT_LIMIT = 32;

    private final Awards awards;
    private final SourceCatalogue.Lookup sources;
    private final WorldMarks marks;
    private final LedgerMaintenance ledger;
    private final AntiFarm antiFarm;
    private final Scheduler scheduler;

    public BlockListener(
            Awards awards,
            SourceCatalogue.Lookup sources,
            WorldMarks marks,
            LedgerMaintenance ledger,
            AntiFarm antiFarm,
            Scheduler scheduler) {
        this.awards = Objects.requireNonNull(awards, "awards");
        this.sources = Objects.requireNonNull(sources, "sources");
        this.marks = Objects.requireNonNull(marks, "marks");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.antiFarm = Objects.requireNonNull(antiFarm, "antiFarm");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (!sources.current().paysForBlock(Blocks.materialOf(block))) {
            return;
        }
        BlockRef where = Blocks.refOf(block);
        marks.forget(where);
        marks.remember(where, WorldMarks.Mark.PLACED);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        BlockRef where = Blocks.refOf(block);
        boolean refused = event.isCancelled();
        Occurrence occurrence = occurrenceOf(block, player, refused);

        long brokeAt = System.currentTimeMillis();
        Runnable stamp = refused ? () -> {} : () -> antiFarm.stampBreak(where, brokeAt);
        if (needsASecondLook(occurrence)) {
            scheduler.regionLater(
                    block.getLocation(), ONE_TICK, () -> awardAfterCheck(player, block, occurrence, stamp));
        } else {
            awards.award(player.getUniqueId(), occurrence, Optional.of(where), Optional.empty(), stamp);
        }
        paySupported(player, block, refused);
        if (refused) {
            return;
        }
        marks.forget(where);
    }

    private void paySupported(Player player, Block broken, boolean refused) {
        Block above = broken.getRelative(BlockFace.UP);
        for (int step = 0; step < SUPPORT_LIMIT; step++) {
            Optional<XpSource> supported =
                    sources.current().supportedBy(Blocks.materialOf(above), BlockFace.DOWN.name());
            if (supported.isEmpty()) {
                return;
            }
            Occurrence occurrence = occurrenceOf(above, player, refused);
            awards.award(player.getUniqueId(), occurrence, Optional.of(Blocks.refOf(above)), Optional.empty());
            if (!refused) {
                marks.forget(Blocks.refOf(above));
            }
            above = above.getRelative(BlockFace.UP);
        }
    }

    private void awardAfterCheck(Player player, Block block, Occurrence before, Runnable stamp) {
        Occurrence after = before.withStates(Blocks.statesOf(block.getBlockData()));
        if (!sources.current().afterStatesHold(before, after)) {
            stamp.run();
            return;
        }
        awards.award(player.getUniqueId(), before, Optional.of(Blocks.refOf(block)), Optional.empty(), stamp);
    }

    private boolean needsASecondLook(Occurrence occurrence) {
        return sources.current().hasAfterStates(occurrence);
    }

    private Occurrence occurrenceOf(Block block, Player player, boolean cancelled) {
        return Occurrence.of(SourceType.BLOCK_BREAK, Blocks.materialOf(block))
                .withStates(Blocks.statesOf(block.getBlockData()))
                .withItem(com.uxplima.skills.adapter.outbound.Items.view(
                        player.getInventory().getItemInMainHand()))
                .cancelledBy(cancelled);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        moveAll(event.getBlocks(), event.getDirection());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        moveAll(event.getBlocks(), event.getDirection());
    }

    private void moveAll(List<Block> blocks, BlockFace direction) {
        List<BlockRef> refs = new java.util.ArrayList<>(blocks.size());
        for (Block block : blocks) {
            refs.add(Blocks.refOf(block));
        }
        ledger.pushed(refs, direction.getModX(), direction.getModY(), direction.getModZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFallingBlock(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof FallingBlock block)) {
            return;
        }
        BlockRef where = Blocks.refOf(event.getBlock());
        if (event.getTo().isAir()) {
            ledger.startedFalling(block.getUniqueId(), where);
            return;
        }
        ledger.landed(block.getUniqueId(), where);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGrow(StructureGrowEvent event) {
        marks.forget(Blocks.refOf(event.getLocation()));
        for (org.bukkit.block.BlockState grown : event.getBlocks()) {
            marks.forget(
                    new BlockRef(event.getLocation().getWorld().getName(), grown.getX(), grown.getY(), grown.getZ()));
        }
        Player planter = event.getPlayer();
        if (planter == null) {
            return;
        }
        awards.award(
                planter.getUniqueId(),
                Occurrence.of(
                        SourceType.DISCOVERY,
                        ContentNames.upperOf(event.getLocation().getBlock())),
                Optional.of(Blocks.refOf(event.getLocation())),
                Optional.empty());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFertilize(BlockFertilizeEvent event) {
        long now = System.currentTimeMillis();
        antiFarm.stampBoneMeal(Blocks.refOf(event.getBlock()), now);
        for (org.bukkit.block.BlockState grown : event.getBlocks()) {
            antiFarm.stampBoneMeal(
                    new BlockRef(event.getBlock().getWorld().getName(), grown.getX(), grown.getY(), grown.getZ()), now);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onForm(BlockFormEvent event) {
        BlockRef where = Blocks.refOf(event.getBlock());
        if (!sources.current().paysForBlock(event.getNewState().getType().name())) {
            return;
        }
        marks.remember(where, WorldMarks.Mark.GENERATED);
    }
}
