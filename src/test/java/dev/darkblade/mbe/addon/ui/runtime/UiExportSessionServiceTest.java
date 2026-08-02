package dev.darkblade.mbe.addon.ui.runtime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UiExportSessionServiceTest {

    @TempDir
    Path tempDir;

    private UiExportSessionService sessionService;

    @BeforeEach
    void setUp() {
        sessionService = new UiExportSessionService(tempDir, 1000L);
    }

    @Test
    void testStartSessionSuccess() {
        UUID playerUuid = UUID.randomUUID();
        UiExportSessionService.SessionStartResult result = sessionService.startSession(playerUuid, "my_panel", false);

        assertEquals(UiExportSessionService.SessionStartResult.SUCCESS, result);

        Optional<UiExportSessionService.ExportSession> session = sessionService.getSession(playerUuid);
        assertTrue(session.isPresent());
        assertEquals("my_panel", session.get().panelId());
    }

    @Test
    void testFileAlreadyExistsWithoutOverwrite() throws IOException {
        UUID playerUuid = UUID.randomUUID();
        Files.createFile(tempDir.resolve("existing_panel.yml"));

        UiExportSessionService.SessionStartResult result = sessionService.startSession(playerUuid, "existing_panel", false);
        assertEquals(UiExportSessionService.SessionStartResult.FILE_ALREADY_EXISTS, result);
        assertTrue(sessionService.getSession(playerUuid).isEmpty());
    }

    @Test
    void testFileAlreadyExistsWithOverwrite() throws IOException {
        UUID playerUuid = UUID.randomUUID();
        Files.createFile(tempDir.resolve("existing_panel.yml"));

        UiExportSessionService.SessionStartResult result = sessionService.startSession(playerUuid, "existing_panel", true);
        assertEquals(UiExportSessionService.SessionStartResult.SUCCESS, result);
        assertTrue(sessionService.getSession(playerUuid).isPresent());
    }

    @Test
    void testInvalidPanelId() {
        UUID playerUuid = UUID.randomUUID();
        assertEquals(UiExportSessionService.SessionStartResult.INVALID_PANEL_ID, sessionService.startSession(playerUuid, "invalid id!", false));
        assertEquals(UiExportSessionService.SessionStartResult.INVALID_PANEL_ID, sessionService.startSession(playerUuid, "", false));
    }

    @Test
    void testSessionExpiration() throws InterruptedException {
        UUID playerUuid = UUID.randomUUID();
        sessionService.startSession(playerUuid, "my_panel", false);

        assertTrue(sessionService.getSession(playerUuid).isPresent());

        Thread.sleep(1100L);

        assertTrue(sessionService.getSession(playerUuid).isEmpty());
    }
}
