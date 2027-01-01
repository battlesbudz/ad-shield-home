package app.adshield.home;

/**
 * Pure logic for the Updates card: which pieces are checked, what each
 * row says, and when an automatic check may start. No Android, no
 * network, so it can be unit tested.
 */
public final class UpdateCheck {
    /** Minimum gap between automatic checks, so rotating the phone or
     *  reopening the hub rapidly does not spam GitHub. */
    public static final long AUTO_DEBOUNCE_MS = 60_000L;

    private UpdateCheck() { }

    /** Every downloadable piece gets an Updates row, MicroG included. */
    public static Installer.Piece[] pieces() {
        return Installer.CATALOG;
    }

    /**
     * Row text for one piece. installedVersion is null/empty when the
     * piece is not installed; latestTag is null/empty when the newest
     * release could not be read (no network, rate limit, bad reply).
     */
    public static String rowText(String displayName, String installedVersion,
                                 String latestTag) {
        boolean installed = installedVersion != null
                && !installedVersion.trim().isEmpty();
        String latest = Versioning.normalizeTag(latestTag);
        if (latest.isEmpty()) {
            return displayName + " · "
                    + (installed ? "installed " + installedVersion + " · " : "")
                    + "could not check";
        }
        if (!installed) {
            return displayName + " · not installed · latest v" + latest;
        }
        if (Versioning.compare(installedVersion, latest) >= 0) {
            return displayName + " · installed " + installedVersion
                    + " · latest v" + latest + " · up to date";
        }
        return displayName + " · installed " + installedVersion
                + " · update available: v" + latest;
    }

    /** Placeholder row while that piece's answer is still coming. */
    public static String checkingText(String displayName, String installedVersion) {
        boolean installed = installedVersion != null
                && !installedVersion.trim().isEmpty();
        return displayName + " · "
                + (installed ? "installed " + installedVersion + " · " : "not installed · ")
                + "checking…";
    }

    /**
     * Whether an automatic check (hub opened) may start now. Never while
     * one is already running; not again inside the debounce window
     * unless what is installed changed since the last check (for example
     * returning from the installer), so rows never sit stale after an
     * install. A manual tap bypasses the window but not an in-flight run.
     */
    public static boolean shouldCheck(boolean manual, boolean inFlight,
                                      long nowMs, long lastStartedMs,
                                      boolean installedChanged) {
        if (inFlight) return false;
        if (manual || installedChanged) return true;
        if (lastStartedMs <= 0) return true;
        return nowMs - lastStartedMs >= AUTO_DEBOUNCE_MS;
    }
}
