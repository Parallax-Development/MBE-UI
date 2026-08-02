package dev.darkblade.mbe.addon.ui.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class UiExportSessionService {

    public record ExportSession(
        UUID playerUuid,
        String panelId,
        boolean overwrite,
        long createdAtMillis
    ) {
        public ExportSession {
            Objects.requireNonNull(playerUuid, "playerUuid");
            Objects.requireNonNull(panelId, "panelId");
        }

        public boolean isExpired(long timeoutMillis, long nowMillis) {
            return nowMillis - createdAtMillis > timeoutMillis;
        }
    }

    public enum SessionStartResult {
        SUCCESS,
        FILE_ALREADY_EXISTS,
        INVALID_PANEL_ID
    }

    private final Path exportsDirectory;
    private final long timeoutMillis;
    private final Map<UUID, ExportSession> activeSessions = new ConcurrentHashMap<>();

    public UiExportSessionService(Path exportsDirectory) {
        this(exportsDirectory, 30_000L);
    }

    public UiExportSessionService(Path exportsDirectory, long timeoutMillis) {
        this.exportsDirectory = Objects.requireNonNull(exportsDirectory, "exportsDirectory");
        this.timeoutMillis = timeoutMillis;
    }

    public SessionStartResult startSession(UUID playerUuid, String panelId, boolean overwrite) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        if (panelId == null || panelId.isBlank() || !panelId.matches("^[a-zA-Z0-9_-]+$")) {
            return SessionStartResult.INVALID_PANEL_ID;
        }

        Path targetFile = exportsDirectory.resolve(panelId + ".yml");
        if (Files.exists(targetFile) && !overwrite) {
            return SessionStartResult.FILE_ALREADY_EXISTS;
        }

        cleanExpiredSessions();

        activeSessions.put(playerUuid, new ExportSession(playerUuid, panelId, overwrite, System.currentTimeMillis()));
        return SessionStartResult.SUCCESS;
    }

    public Optional<ExportSession> getSession(UUID playerUuid) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        ExportSession session = activeSessions.get(playerUuid);
        if (session == null) {
            return Optional.empty();
        }
        if (session.isExpired(timeoutMillis, System.currentTimeMillis())) {
            activeSessions.remove(playerUuid);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    public void removeSession(UUID playerUuid) {
        if (playerUuid != null) {
            activeSessions.remove(playerUuid);
        }
    }

    public void cleanExpiredSessions() {
        long now = System.currentTimeMillis();
        activeSessions.entrySet().removeIf(entry -> entry.getValue().isExpired(timeoutMillis, now));
    }

    public Path getExportsDirectory() {
        return exportsDirectory;
    }
}
