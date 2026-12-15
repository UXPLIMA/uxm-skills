package com.uxplima.skills.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.skills.adapter.outbound.SkillsSettings;
import com.uxplima.skills.application.port.Claims;
import com.uxplima.uxmlib.content.ContentNames;

public final class ActivatorListener implements Listener {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final Supplier<SkillsSettings.Activator> settings;
    private final Claims claims;
    private final Consumer<Player> open;

    public ActivatorListener(Supplier<SkillsSettings.Activator> settings, Claims claims, Consumer<Player> open) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.open = Objects.requireNonNull(open, "open");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        SkillsSettings.Activator live = settings.get();
        if (!live.enabled() || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || !ContentNames.upperOf(block).equals(live.material())) {
            return;
        }
        if (!live.verticalFaces() && event.getBlockFace() != BlockFace.UP) {
            return;
        }
        if (!live.name().isEmpty() && !named(block, live.name())) {
            return;
        }
        if (!claims.mayUse(event.getPlayer().getUniqueId(), Blocks.refOf(block))) {
            return;
        }
        event.setCancelled(true);
        open.accept(event.getPlayer());
    }

    private static boolean named(Block block, String wanted) {
        if (!(block.getState() instanceof org.bukkit.Nameable nameable)) {
            return false;
        }
        var name = nameable.customName();
        if (name == null) {
            return false;
        }
        return PLAIN.serialize(name).toLowerCase(Locale.ROOT).contains(wanted.toLowerCase(Locale.ROOT));
    }
}
