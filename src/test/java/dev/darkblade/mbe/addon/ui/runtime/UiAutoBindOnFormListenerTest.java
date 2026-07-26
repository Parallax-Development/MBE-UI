package dev.darkblade.mbe.addon.ui.runtime;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import dev.darkblade.mbe.api.event.MultiblockFormEvent;
import dev.darkblade.mbe.api.logging.EngineLogger;
import dev.darkblade.mbe.api.logging.LogKv;
import dev.darkblade.mbe.api.logging.LogLevel;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.api.ui.binding.PanelBindingLinkService;
import dev.darkblade.mbe.api.ui.runtime.PanelDefinition;
import dev.darkblade.mbe.api.ui.runtime.PanelId;
import dev.darkblade.mbe.api.event.EventBusService;
import dev.darkblade.mbe.api.event.MBEEvent;
import dev.darkblade.mbe.core.domain.BlockMatcher;
import dev.darkblade.mbe.core.domain.DisplayNameConfig;
import dev.darkblade.mbe.core.domain.MultiblockInstance;
import dev.darkblade.mbe.core.domain.MultiblockType;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class UiAutoBindOnFormListenerTest {
    private ServerMock server;

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @org.junit.jupiter.api.Disabled("MockBukkit and Spigot API version conflict")
    @Test
    void autoBindUsesGlobalBindingsOnForm(@TempDir Path tempDir) throws Exception {
        server = MockBukkit.mock();
        World world = server.addSimpleWorld("world");
        world.getBlockAt(10, 64, 10).setType(Material.DIAMOND_BLOCK);

        PanelViewService panelViewService = new InMemoryPanelViewService();
        dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser parser = new dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser();
        UiPanelLoaderService loader = new UiPanelLoaderService(panelViewService, parser);
        dev.darkblade.mbe.api.logging.EngineLogger dummyLogger = (level, msg, t, fields) -> {};
        UiPanelModelResolver modelResolver = new UiPanelModelResolver(panelViewService, dummyLogger);
        Path panelsDir = tempDir.resolve("panels");
        Files.createDirectories(panelsDir);
        Files.writeString(panelsDir.resolve("example.yml"), """
            type: inventory
            title: '&aPanel'
            rows: 1
            items:
              only:
                material: STONE
            layout:
              0:
                - only
            """);
        loader.reload(panelsDir, new dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser());

        UiGlobalBindingsConfig config = new UiGlobalBindingsConfig(Map.of(
                "test_machine",
                new UiGlobalBindingsConfig.BindingRule(true, "example", "click")
        ));

        CaptureLinkService links = new CaptureLinkService();
        EngineLogger logger = new EngineLogger() {
            @Override
            public void log(LogLevel level, String message, Throwable throwable, LogKv... fields) {
            }
        };
        UiAutoBindOnFormListener listener = new UiAutoBindOnFormListener(new DummyEventBus(), config, modelResolver, links, logger);

        MultiblockType type = createType("test_machine");
        MultiblockInstance instance = new MultiblockInstance(type, world.getBlockAt(10, 64, 10).getLocation(), BlockFace.NORTH);
        listener.onMultiblockForm(new MultiblockFormEvent(instance, null));

        assertTrue(links.called);
        assertEquals("example", links.panelId);
        assertEquals("click", links.trigger);
    }

    private MultiblockType createType(String id) {
        BlockMatcher matcher = block -> true;
        return new MultiblockType(
                dev.darkblade.mbe.api.util.NamespacedKey.parse(id),
                "1.0.0",
                new Vector(0, 0, 0),
                matcher,
                List.of(),
                true,
                Map.of(),
                Map.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                new DisplayNameConfig("", false, "hologram"),
                20
        );
    }

    private static final class CaptureLinkService implements PanelBindingLinkService {
        private boolean called;
        private String panelId;
        private String trigger;

        @Override
        public boolean linkPanelToBlock(String panelId, org.bukkit.block.Block block, String triggerType) {
            this.called = true;
            this.panelId = panelId;
            this.trigger = triggerType;
            return true;
        }
    }

    private static final class InMemoryPanelViewService implements PanelViewService {
        private final Map<PanelId, PanelDefinition> panels = new LinkedHashMap<>();

        @Override
        public void registerPanel(PanelId id, PanelDefinition panel) {
            panels.put(id, panel);
        }

        @Override
        public Optional<PanelDefinition> getPanel(PanelId id) {
            return Optional.ofNullable(panels.get(id));
        }

        @Override
        public Map<PanelId, PanelDefinition> getAllPanels() {
            return Map.copyOf(panels);
        }

        @Override
        public boolean unregisterPanel(PanelId id) {
            return panels.remove(id) != null;
        }

        @Override
        public void openPanel(org.bukkit.entity.Player player, String panelId) {
        }
    }

    private static final class DummyEventBus implements EventBusService {
		@Override public String getServiceId() { return "EventBusService"; }
        @Override
        public void publish(MBEEvent event) {}

        @Override
        public <T extends MBEEvent> void subscribe(Class<T> eventClass, java.util.function.Consumer<T> listener) {}

        @Override
        public <T extends MBEEvent> void unsubscribe(Class<T> eventClass, java.util.function.Consumer<T> listener) {}
    }
}
