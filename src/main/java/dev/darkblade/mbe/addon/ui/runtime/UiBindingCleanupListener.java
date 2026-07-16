package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.event.MultiblockBreakEvent;
import dev.darkblade.mbe.api.logging.EngineLogger;
import dev.darkblade.mbe.api.logging.LogKv;
import dev.darkblade.mbe.api.logging.LogLevel;
import dev.darkblade.mbe.api.ui.binding.PanelBindingMutationService;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import dev.darkblade.mbe.api.event.EventBusService;

import java.util.Objects;

public final class UiBindingCleanupListener implements Listener {
    private final PanelBindingMutationService bindings;
    private final EngineLogger log;

    public UiBindingCleanupListener(EventBusService eventBus, PanelBindingMutationService bindings, EngineLogger log) {
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        this.log = Objects.requireNonNull(log, "log");
        eventBus.subscribe(MultiblockBreakEvent.class, this::onMultiblockBreak);
    }

    public void onMultiblockBreak(MultiblockBreakEvent event) {
        if (event == null || event.getMultiblock() == null || event.getMultiblock().anchorLocation() == null) {
            return;
        }
        Block block = event.getMultiblock().anchorLocation().getBlock();
        unlinkByBlock(block, "multiblock-break");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event == null || event.getBlock() == null) {
            return;
        }
        unlinkByBlock(event.getBlock(), "block-break");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (event == null) {
            return;
        }
        for (Block block : event.blockList()) {
            unlinkByBlock(block, "entity-explode");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (event == null) {
            return;
        }
        for (Block block : event.blockList()) {
            unlinkByBlock(block, "block-explode");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldUnload(WorldUnloadEvent event) {
        if (event == null || event.getWorld() == null) {
            return;
        }
        String worldName = event.getWorld().getName();
        int removed = bindings.unlinkByWorld(worldName);
        if (removed > 0) {
            log.log(
                    LogLevel.DEBUG,
                    "Panel bindings removed by world unload",
                    null,
                    LogKv.kv("world", worldName),
                    LogKv.kv("removed", removed)
            );
        }
    }

    private void unlinkByBlock(Block block, String reason) {
        if (block == null || block.getWorld() == null) {
            return;
        }
        boolean removed = bindings.unlinkByBlock(block);
        if (!removed) {
            return;
        }
        Location location = block.getLocation();
        log.log(
                LogLevel.DEBUG,
                "Panel binding removed",
                null,
                LogKv.kv("reason", reason),
                LogKv.kv("world", location.getWorld() == null ? "null" : location.getWorld().getName()),
                LogKv.kv("x", location.getBlockX()),
                LogKv.kv("y", location.getBlockY()),
                LogKv.kv("z", location.getBlockZ())
        );
    }
}
