package app.adshield.home;

import org.junit.Test;
import static org.junit.Assert.*;

public class PackagesTest {
    @Test public void detectedPackageConstantsAreExact() {
        assertEquals("app.adshield.blocker", Packages.AD_SHIELD);
        assertEquals("app.adfreetube.setup", Packages.TUBE_SETUP);
        assertEquals("app.morphe.android.gms", Packages.MICROG);
        assertEquals("app.adshield.home", Packages.HUB);
        assertArrayEquals(new String[]{"app.morphe.android.youtube", "com.google.android.youtube.morphe"}, Packages.PATCHED_YOUTUBE);
    }

    @Test public void spotubeCandidatesPreferV6AndExcludeFlatpakId() {
        assertEquals("org.spotube.spotube", Packages.SPOTUBE[0]);
        assertEquals("org.spotube.spotube.nightly", Packages.SPOTUBE[1]);
        assertEquals("oss.krtirtho.spotube", Packages.SPOTUBE[Packages.SPOTUBE.length - 1]);
        for (String candidate : Packages.SPOTUBE) assertNotEquals("com.github.KRTirtho.spotube", candidate);
    }
}
