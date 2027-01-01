package app.adshield.home;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;

public class InstallerTest {
    @Test public void catalogReposAndPackagesAreExact() {
        assertEquals("battlesbudz/ad-shield", Installer.AD_SHIELD.repo);
        assertArrayEquals(new String[]{"app.adshield.blocker"},
                Installer.AD_SHIELD.expectedPackages);
        assertEquals("battlesbudz/morphe-manager", Installer.TUBE_SETUP.repo);
        assertArrayEquals(new String[]{"app.adfreetube.setup"},
                Installer.TUBE_SETUP.expectedPackages);
        assertEquals("MorpheApp/morphe-microg", Installer.MICROG.repo);
        assertArrayEquals(new String[]{"app.morphe.android.gms"},
                Installer.MICROG.expectedPackages);
        assertEquals("team-spotube/spotube", Installer.SPOTUBE.repo);
        assertArrayEquals(new String[]{"org.spotube.spotube",
                        "org.spotube.spotube.nightly", "oss.krtirtho.spotube"},
                Installer.SPOTUBE.expectedPackages);
        assertEquals("battlesbudz/ad-shield-home", Installer.HUB.repo);
        assertArrayEquals(new String[]{"app.adshield.home"},
                Installer.HUB.expectedPackages);
        assertEquals(5, Installer.CATALOG.length);
    }

    @Test public void adShieldPicksApkOverChecksumAndTextAssets() {
        assertEquals("ad-shield-0.3.3.apk", Installer.pickAssetName(
                Installer.AD_SHIELD, Arrays.asList(
                        "ad-shield-0.3.3.apk.sha256",
                        "ad-shield-0.3.3.apk",
                        "notes.txt",
                        "ad-shield-home-0.1.2.apk")));
        assertNull(Installer.pickAssetName(Installer.AD_SHIELD,
                Collections.singletonList("ad-shield-0.3.3.apk.sha256")));
    }

    @Test public void tubeSetupAndHubPickTheirOwnApks() {
        assertEquals("ad-free-tube-setup-1.2.apk", Installer.pickAssetName(
                Installer.TUBE_SETUP, Arrays.asList(
                        "ad-free-tube-setup-1.2.apk.sha256",
                        "ad-free-tube-setup-1.2.apk")));
        assertEquals("ad-shield-home-0.1.2.apk", Installer.pickAssetName(
                Installer.HUB, Arrays.asList(
                        "ad-shield-0.3.3.apk",
                        "ad-shield-home-0.1.2.apk")));
    }

    @Test public void microgPicksOnlyIconArm64Build() {
        assertEquals("microg-8.0.2-icon-arm64-v8a.apk", Installer.pickAssetName(
                Installer.MICROG, Arrays.asList(
                        "microg-8.0.2-icon-armeabi-v7a.apk",
                        "microg-8.0.2-noicon-arm64-v8a.apk",
                        "microg-8.0.2-icon-arm64-v8a.apk")));
        assertNull(Installer.pickAssetName(Installer.MICROG, Arrays.asList(
                "microg-8.0.2-icon-armeabi-v7a.apk",
                "microg-8.0.2-noicon-arm64-v8a.apk")));
    }

    @Test public void spotubePicksAllArchApkWithAndroidFallback() {
        assertEquals("Spotube-android-all-arch.apk", Installer.pickAssetName(
                Installer.SPOTUBE, Arrays.asList(
                        "Spotube-linux-x86_64.tar.gz",
                        "Spotube-android-arm64.apk",
                        "Spotube-android-all-arch.apk")));
        assertEquals("Spotube-android-arm64.apk", Installer.pickAssetName(
                Installer.SPOTUBE, Arrays.asList(
                        "Spotube-android.aab",
                        "Spotube-android.zip",
                        "Spotube-android-arm64.apk")));
        assertNull(Installer.pickAssetName(Installer.SPOTUBE, Arrays.asList(
                "Spotube-android.aab", "Spotube-windows.exe")));
    }

    @Test public void noMatchReturnsNull() {
        assertNull(Installer.pickAssetName(Installer.AD_SHIELD,
                Collections.<String>emptyList()));
        assertNull(Installer.pickAssetName(null,
                Collections.singletonList("ad-shield-0.3.3.apk")));
    }
}
