package dev.darkblade.mbe.addon.ui;

import dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser;
import dev.darkblade.mbe.addon.ui.runtime.UiActionExecutor;
import dev.darkblade.mbe.addon.ui.runtime.UiTextFormatter;
import dev.darkblade.mbe.addon.ui.runtime.UiAddonConfig;
import dev.darkblade.mbe.addon.ui.runtime.UiCommandService;
import dev.darkblade.mbe.addon.ui.runtime.UiBindingCleanupListener;
import dev.darkblade.mbe.addon.ui.runtime.UiAutoBindOnFormListener;
import dev.darkblade.mbe.addon.ui.runtime.UiGlobalBindingsConfig;
import dev.darkblade.mbe.addon.ui.runtime.UiInventoryRuntime;
import dev.darkblade.mbe.addon.ui.runtime.UiMultiblockListener;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelOpenService;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelLoaderService;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelModelResolver;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelMappingRegistryImpl;
import dev.darkblade.mbe.addon.ui.runtime.UiExportSessionService;
import dev.darkblade.mbe.addon.ui.runtime.UiExportBlockListener;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelExporterService;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelYamlExporter;
import dev.darkblade.mbe.addon.ui.runtime.UiChatPromptService;
import dev.darkblade.mbe.api.addon.AddonContext;
import dev.darkblade.mbe.api.addon.AddonException;
import dev.darkblade.mbe.api.addon.MultiblockAddon;
import dev.darkblade.mbe.api.compat.InventoryCompatService;

import dev.darkblade.mbe.api.logging.AddonLogger;
import dev.darkblade.mbe.api.logging.LogKv;
import dev.darkblade.mbe.api.logging.LogLevel;
import dev.darkblade.mbe.api.ui.binding.PanelBindingLinkService;
import dev.darkblade.mbe.api.ui.binding.PanelBindingMutationService;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.api.ui.PanelDirectoryRegistry;
import dev.darkblade.mbe.api.ui.PanelMappingRegistry;
import dev.darkblade.mbe.api.ui.runtime.PanelOpenService;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.ServicePriority;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public final class MbeUiAddon implements MultiblockAddon {
    private static final String ADDON_ID = "mbe-ui";
    private final String version = "1.2.0";

    private AddonContext context;
    private AddonLogger log;
    private UiPanelLoaderService loader;
    private UiPanelModelResolver modelResolver;
    private PanelViewService panelViewService;
    private UiPanelYamlParser parser;
    private UiInventoryRuntime inventoryRuntime;
    private UiActionExecutor actionExecutor;
    private UiAddonConfig config;
    private UiGlobalBindingsConfig globalBindings;
    private Path panelsDirectory;
    private Path globalBindingsPath;
    private Path exportsDirectory;
    private UiBindingCleanupListener bindingCleanupListener;
    private UiAutoBindOnFormListener autoBindOnFormListener;
    private UiMultiblockListener multiblockListener;
    private UiExportBlockListener exportBlockListener;
    private UiExportSessionService exportSessionService;
    private UiPanelMappingRegistryImpl mappingRegistry;
    private dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistry callbackRegistry;
    private org.bukkit.scheduler.BukkitTask updateTask;

    @Override
    public String getId() {
        return ADDON_ID;
    }

    @Override
    public String getVersion() {
        return version;
    }

    @Override
    public void onLoad(AddonContext context) throws AddonException {
        this.context = Objects.requireNonNull(context, "context");
        this.log = context.getLogger();
        PanelViewService panelViewService = context.getService(PanelViewService.class);
        if (panelViewService == null) {
            throw new AddonException(ADDON_ID, "PanelViewService no disponible", null, true, AddonException.Phase.LOAD,
                    "panel-view-service");
        }
        this.panelViewService = panelViewService;
        this.parser = new UiPanelYamlParser();
        this.loader = new UiPanelLoaderService(panelViewService, this.parser);
        this.modelResolver = new UiPanelModelResolver(panelViewService, log);
        this.mappingRegistry = new UiPanelMappingRegistryImpl();

        context.exposeService(PanelDirectoryRegistry.class, this.loader, ServicePriority.Normal);
        context.exposeService(PanelMappingRegistry.class, this.mappingRegistry, ServicePriority.Normal);
        context.registerService(PanelDirectoryRegistry.class, this.loader);
        context.registerService(PanelMappingRegistry.class, this.mappingRegistry);

        this.panelsDirectory = context.getDataFolder().resolve("panels");
        this.globalBindingsPath = context.getDataFolder().resolve("global-bindings.yml");
        this.exportsDirectory = context.getDataFolder().resolve("exports");

        ensureDirectories();
        ensureDefaultPanel();
        ensureDefaultGlobalBindings();
        this.config = UiAddonConfig.load(context.getDataFolder().resolve("config.yml").toFile());
        this.globalBindings = loadGlobalBindings();

        dev.darkblade.mbe.api.i18n.I18nService i18n = context.getService(dev.darkblade.mbe.api.i18n.I18nService.class);
        UiTextFormatter formatter = new UiTextFormatter(i18n);
        this.actionExecutor = new UiActionExecutor(log, formatter);
        UiChatPromptService chatPromptService = new UiChatPromptService(formatter,
                (player, action) -> actionExecutor.execute(action, player, null, java.util.Map.of()));
        this.actionExecutor.setChatPromptService(chatPromptService);
        context.registerListener(chatPromptService);

        this.callbackRegistry = new dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistryImpl();
        context.exposeService(dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistry.class, this.callbackRegistry, ServicePriority.Normal);
        context.registerService(dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistry.class, this.callbackRegistry);

        InventoryCompatService inventoryCompatService = context.getService(InventoryCompatService.class);
        this.inventoryRuntime = new UiInventoryRuntime(modelResolver, actionExecutor, inventoryCompatService,
                formatter, this.config, log, this.callbackRegistry);

        this.exportSessionService = new UiExportSessionService(exportsDirectory);
        UiPanelYamlExporter yamlExporter = new UiPanelYamlExporter();
        UiPanelExporterService exporterService = new UiPanelExporterService(yamlExporter);
        if (exportBlockListener != null) {
            HandlerList.unregisterAll(exportBlockListener);
            exportBlockListener = null;
        }
        this.exportBlockListener = new UiExportBlockListener(exportSessionService, exporterService, formatter, log);
        context.registerListener(exportBlockListener);

        if (bindingCleanupListener != null) {
            HandlerList.unregisterAll(bindingCleanupListener);
            bindingCleanupListener = null;
        }
        if (autoBindOnFormListener != null) {
            autoBindOnFormListener = null;
        }
        if (multiblockListener != null) {
            multiblockListener = null;
        }

        context.registerListener(inventoryRuntime);
        dev.darkblade.mbe.api.platform.PlatformService platformService = context
                .getService(dev.darkblade.mbe.api.platform.PlatformService.class);
        dev.darkblade.mbe.api.event.EventBusService eventBus = context
                .getService(dev.darkblade.mbe.api.event.EventBusService.class);
        multiblockListener = new UiMultiblockListener(eventBus, config, inventoryRuntime, platformService,
                mappingRegistry, log);
        PanelBindingMutationService mutationService = context.getService(PanelBindingMutationService.class);
        if (mutationService != null) {
            bindingCleanupListener = new UiBindingCleanupListener(eventBus, mutationService, log);
            context.registerListener(bindingCleanupListener);
        } else {
            log.log(LogLevel.WARN,
                    "mbe-ui no encontró PanelBindingMutationService; cleanup automático de links deshabilitado", null);
        }
        PanelBindingLinkService linkService = context.getService(PanelBindingLinkService.class);
        if (linkService != null) {
            autoBindOnFormListener = new UiAutoBindOnFormListener(eventBus, globalBindings, modelResolver, linkService,
                    log);
        } else {
            log.log(LogLevel.WARN, "mbe-ui no encontró PanelBindingLinkService; auto-link en ensamblado deshabilitado",
                    null);
        }

        UiCommandService service = new UiCommandService(loader, panelViewService, this::reloadPanels, inventoryRuntime,
                formatter, exportSessionService);
        dev.darkblade.mbe.api.command.CommandRegistrationService cmdRegistry = context
                .getService(dev.darkblade.mbe.api.command.CommandRegistrationService.class);
        if (cmdRegistry != null) {
            cmdRegistry.registerCommandClass(service);
        }
        context.registerService(PanelOpenService.class, new UiPanelOpenService(inventoryRuntime));

        log.log(
                LogLevel.INFO,
                "mbe-ui loaded",
                null);
    }

    @Override
    public void onEnable() throws AddonException {
        UiPanelLoaderService.UiPanelReloadReport report = reloadPanels();
        if (log != null) {
            log.log(
                    LogLevel.INFO,
                    "mbe-ui enabled",
                    null,
                    LogKv.kv("loadedPanels", report.loadedPanels()),
                    LogKv.kv("failedPanels", report.failedPanels()));
        }

        if (updateTask != null) {
            updateTask.cancel();
        }
        org.bukkit.plugin.Plugin plugin = (org.bukkit.plugin.Plugin) context
                .getService(dev.darkblade.mbe.api.platform.PlatformService.class)
                .unwrap(null, org.bukkit.plugin.Plugin.class);
        if (plugin != null) {
            int period = config.globalUpdateTaskPeriod();
            if (period < 1)
                period = 1;
            updateTask = org.bukkit.Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (inventoryRuntime != null) {
                    inventoryRuntime.tick();
                }
            }, period, period);
        }
    }

    @Override
    public void onDisable() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        if (exportBlockListener != null) {
            HandlerList.unregisterAll(exportBlockListener);
            exportBlockListener = null;
        }
        if (bindingCleanupListener != null) {
            HandlerList.unregisterAll(bindingCleanupListener);
            bindingCleanupListener = null;
        }
        if (autoBindOnFormListener != null) {
            autoBindOnFormListener = null;
        }
        if (multiblockListener != null) {
            multiblockListener = null;
        }
        if (inventoryRuntime != null) {
            inventoryRuntime.clear();
        }
        if (loader != null) {
            loader.clearRegistered();
        }
        if (log != null) {
            log.log(LogLevel.INFO, "mbe-ui disabled", null);
        }
    }

    private UiPanelLoaderService.UiPanelReloadReport reloadPanels() {
        UiPanelLoaderService.UiPanelReloadReport report = loader.reload(panelsDirectory, parser);
        for (var entry : report.errors().entrySet()) {
            for (var issue : entry.getValue()) {
                log.log(
                        LogLevel.WARN,
                        "mbe-ui panel validation",
                        null,
                        LogKv.kv("panel", entry.getKey()),
                        LogKv.kv("path", issue.path()),
                        LogKv.kv("message", issue.message()));
            }
        }
        return report;
    }

    private void ensureDirectories() throws AddonException {
        try {
            Files.createDirectories(context.getDataFolder());
            Files.createDirectories(panelsDirectory);
            Files.createDirectories(exportsDirectory);
        } catch (IOException ex) {
            throw new AddonException(ADDON_ID, "No se pudo preparar el directorio de datos", ex, true,
                    AddonException.Phase.LOAD, "data-folder");
        }
    }

    private void ensureDefaultPanel() throws AddonException {
        Path example = panelsDirectory.resolve("example.yml");
        if (Files.exists(example)) {
            return;
        }
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("panels/example.yml")) {
            if (in == null) {
                return;
            }
            Files.copy(in, example);
        } catch (IOException ex) {
            throw new AddonException(ADDON_ID, "No se pudo crear panel de ejemplo", ex, false,
                    AddonException.Phase.LOAD, "default-panel");
        }
    }

    private void ensureDefaultGlobalBindings() throws AddonException {
        if (Files.exists(globalBindingsPath)) {
            return;
        }
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("global-bindings.yml")) {
            if (in == null) {
                return;
            }
            Files.copy(in, globalBindingsPath);
        } catch (IOException ex) {
            throw new AddonException(ADDON_ID, "No se pudo crear global-bindings.yml", ex, false,
                    AddonException.Phase.LOAD, "global-bindings");
        }
    }

    private UiGlobalBindingsConfig loadGlobalBindings() {
        try {
            return UiGlobalBindingsConfig.load(globalBindingsPath.toFile());
        } catch (InvalidConfigurationException ex) {
            log.log(LogLevel.ERROR, "global-bindings.yml inválido, auto-link deshabilitado", ex);
            return UiGlobalBindingsConfig.empty();
        } catch (IOException ex) {
            log.log(LogLevel.ERROR, "No se pudo leer global-bindings.yml, auto-link deshabilitado", ex);
            return UiGlobalBindingsConfig.empty();
        }
    }

    private String resolveVersion() {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("addon.yml")) {
            if (in == null) {
                return "dev";
            }
            YamlConfiguration yaml = YamlConfiguration
                    .loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            String value = yaml.getString("version");
            if (value == null || value.isBlank()) {
                return "dev";
            }
            return value.trim();
        } catch (IOException ex) {
            return "dev";
        }
    }
}
