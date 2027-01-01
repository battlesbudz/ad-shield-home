package app.adshield.home;

import org.junit.Test;
import static org.junit.Assert.*;

public class UpdateCheckTest {
    @Test public void updatesListIncludesMicroGRow() {
        Installer.Piece[] pieces = UpdateCheck.pieces();
        assertEquals(5, pieces.length);
        Installer.Piece microg = null;
        for (Installer.Piece piece : pieces) {
            if ("microg".equals(piece.id)) microg = piece;
        }
        assertNotNull("MicroG must have an Updates row", microg);
        assertEquals("MicroG", microg.displayName);
        assertEquals("MorpheApp/morphe-microg", microg.repo);
        assertArrayEquals(new String[]{Packages.MICROG}, microg.expectedPackages);
    }

    @Test public void microGRowStates() {
        assertEquals("MicroG · installed 8.0.2 · latest v8.0.2 · up to date",
                UpdateCheck.rowText("MicroG", "8.0.2", "v8.0.2"));
        assertEquals("MicroG · installed 8.0.2 · update available: v8.1.0",
                UpdateCheck.rowText("MicroG", "8.0.2", "8.1.0"));
        assertEquals("MicroG · not installed · latest v8.0.2",
                UpdateCheck.rowText("MicroG", "", "v8.0.2"));
        assertEquals("MicroG · not installed · latest v8.0.2",
                UpdateCheck.rowText("MicroG", null, "8.0.2"));
        assertEquals("MicroG · installed 8.0.2 · could not check",
                UpdateCheck.rowText("MicroG", "8.0.2", ""));
        assertEquals("MicroG · could not check",
                UpdateCheck.rowText("MicroG", null, null));
    }

    @Test public void newerInstalledVersionIsUpToDate() {
        assertTrue(UpdateCheck.rowText("Spotube", "6.4.0", "v6.3.0")
                .endsWith("up to date"));
    }

    @Test public void autoCheckTriggersOnOpenAndDebounces() {
        long now = 1_000_000L;
        // First open: no check has ever run.
        assertTrue(UpdateCheck.shouldCheck(false, false, now, 0, false));
        // Rapid reopen / rotation inside the window: no spam.
        assertFalse(UpdateCheck.shouldCheck(false, false, now,
                now - UpdateCheck.AUTO_DEBOUNCE_MS + 1, false));
        // Window passed: auto-check again on open.
        assertTrue(UpdateCheck.shouldCheck(false, false, now,
                now - UpdateCheck.AUTO_DEBOUNCE_MS, false));
        // Returning from an install inside the window: refresh anyway.
        assertTrue(UpdateCheck.shouldCheck(false, false, now, now - 1_000, true));
        // Manual tap always works, unless a check is already running.
        assertTrue(UpdateCheck.shouldCheck(true, false, now, now - 1_000, false));
        assertFalse(UpdateCheck.shouldCheck(true, true, now, 0, false));
        assertFalse(UpdateCheck.shouldCheck(false, true, now, 0, true));
    }
}
