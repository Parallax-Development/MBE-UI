package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.event.MultiblockFormEvent;
import dev.darkblade.mbe.api.logging.EngineLogger;
import dev.darkblade.mbe.api.logging.LogKv;
import dev.darkblade.mbe.api.logging.LogLevel;
import dev.darkblade.mbe.api.ui.binding.PanelBindingLinkService;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Objects;

public final class UiAutoBindOnFormListener implements Listener {
    private final UiGlobalBindingsConfig config;
    private final UiPanelModelResolver panels;
    private final PanelBindingLinkService links;
    private final EngineLogger log;

    public UiAutoBindOnFormListener(UiGlobalBindingsConfig config, UiPanelModelResolver panels, PanelBindingLinkService links, EngineLogger log) {
        this.config = Objects.requireNonNull(config, "config");
        this.panels = Objects.requireNonNull(panels, "panels");
        this.links = Objects.requireNonNull(links, "links");
        this.log = Objects.requireNonNull(log, "log");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMultiblockForm(MultiblockFormEvent event) {
        if (event == null || event.getMultiblock() == null || event.getMultiblock().type() == null) {
            return;
        }
        String multiblockId = event.getMultiblock().type().id();
        UiGlobalBindingsConfig.BindingRule rule = config.ruleFor(multiblockId).orElse(null);
        if (rule == null || !rule.autoLink()) {
            return;
        }
        if (rule.panelId() == null || rule.panelId().isBlank()) {
            return;
        }
        if (panels.get(rule.panelId()).isEmpty()) {
            log.log(
                    LogLevel.WARN,
                    "Auto-binding skipped: panel not found",
                    null,
                    LogKv.kv("multiblock", multiblockId),
                    LogKv.kv("panel", rule.panelId())
            );
            return;
        }
        Location anchor = event.getMultiblock().anchorLocation();
        if (anchor == null || anchor.getWorld() == null) {
            return;
        }
        Block controller = anchor.getBlock();
        boolean linked = links.linkPanelToBlock(rule.panelId(), controller, rule.triggerType());
        if (!linked) {
            return;
        }
        log.log(
                LogLevel.DEBUG,
                "Auto-binding created",
                null,
                LogKv.kv("multiblock", multiblockId),
                LogKv.kv("panel", rule.panelId()),
                LogKv.kv("trigger", rule.triggerType()),
                LogKv.kv("world", anchor.getWorld().getName()),
                LogKv.kv("x", anchor.getBlockX()),
                LogKv.kv("y", anchor.getBlockY()),
                LogKv.kv("z", anchor.getBlockZ())
        );
    }
}
