package app.adshield.home;

import android.content.pm.PackageManager;

/** Shared package identifiers used to detect the companion apps. */
public final class Packages {
    public static final String AD_SHIELD = "app.adshield.blocker";
    public static final String TUBE_SETUP = "app.adfreetube.setup";
    public static final String MICROG = "app.morphe.android.gms";
    public static final String HUB = "app.adshield.home";

    public static final String[] SPOTUBE = {
        "org.spotube.spotube",
        "org.spotube.spotube.nightly",
        "oss.krtirtho.spotube"
    };
    public static final String[] PATCHED_YOUTUBE = {
        "app.morphe.android.youtube",
        "com.google.android.youtube.morphe"
    };

    private Packages() { }

    public static String firstInstalled(PackageManager manager, String[] candidates) {
        for (String candidate : candidates) {
            try {
                manager.getPackageInfo(candidate, 0);
                return candidate;
            } catch (Exception ignored) { }
        }
        return "";
    }
}
