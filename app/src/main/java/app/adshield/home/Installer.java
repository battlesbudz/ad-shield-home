package app.adshield.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Direct download-and-install for each companion piece.
 *
 * A parent taps Download inside this app; the newest release file is
 * downloaded straight from GitHub, checked (size, published fingerprint,
 * package name, and signing key where that check can run), and then handed
 * to Android's own installer. Nothing is installed silently and no web page
 * or browser is ever opened.
 */
public final class Installer {
    public static final String AUTHORITY = "app.adshield.home.fileprovider";
    public static final String APK_MIME = "application/vnd.android.package-archive";
    private static final String USER_AGENT = "Ad-Shield-Home/0.1.2";

    /** One downloadable piece: where it lives and what package it must be. */
    public static final class Piece {
        public final String id;
        public final String displayName;
        public final String repo;
        public final String[] expectedPackages;
        /** Installed packages whose signing key the download must match, in
         *  order; empty when no signing-key check applies. */
        final String[] certReferencePackages;

        Piece(String id, String displayName, String repo,
              String[] expectedPackages, String[] certReferencePackages) {
            this.id = id;
            this.displayName = displayName;
            this.repo = repo;
            this.expectedPackages = expectedPackages;
            this.certReferencePackages = certReferencePackages;
        }
    }

    public static final Piece AD_SHIELD = new Piece(
            "ad-shield", "Ad Shield", "battlesbudz/ad-shield",
            new String[]{Packages.AD_SHIELD},
            new String[]{Packages.AD_SHIELD, Packages.HUB});
    public static final Piece TUBE_SETUP = new Piece(
            "tube-setup", "Tube Setup", "battlesbudz/morphe-manager",
            new String[]{Packages.TUBE_SETUP}, new String[0]);
    public static final Piece MICROG = new Piece(
            "microg", "MicroG", "MorpheApp/morphe-microg",
            new String[]{Packages.MICROG}, new String[0]);
    public static final Piece SPOTUBE = new Piece(
            "spotube", "Spotube", "team-spotube/spotube",
            Packages.SPOTUBE, new String[0]);
    public static final Piece HUB = new Piece(
            "hub", "Ad Shield Home", "battlesbudz/ad-shield-home",
            new String[]{Packages.HUB}, new String[]{Packages.HUB});

    public static final Piece[] CATALOG = {AD_SHIELD, TUBE_SETUP, MICROG, SPOTUBE, HUB};

    private static final Set<String> IN_FLIGHT = new HashSet<>();

    private Installer() { }

    /**
     * Picks the release file for a piece from the asset names in a release.
     * Pure logic, no Android, so it can be unit tested. Returns null when
     * nothing in the release matches; callers must not fall back to a browser.
     */
    public static String pickAssetName(Piece piece, List<String> assetNames) {
        if (piece == null || assetNames == null) return null;
        if ("spotube".equals(piece.id)) {
            for (String name : assetNames) {
                if ("Spotube-android-all-arch.apk".equals(name)) return name;
            }
            for (String name : assetNames) {
                if (name == null) continue;
                String lower = name.toLowerCase(Locale.US);
                if (lower.contains("android") && lower.endsWith(".apk")) return name;
            }
            return null;
        }
        for (String name : assetNames) {
            if (name == null) continue;
            String lower = name.toLowerCase(Locale.US);
            if (!lower.endsWith(".apk")) continue;
            if ("ad-shield".equals(piece.id)
                    && lower.startsWith("ad-shield-")
                    && !lower.startsWith("ad-shield-home-")) return name;
            if ("tube-setup".equals(piece.id)
                    && lower.startsWith("ad-free-tube-setup-")) return name;
            if ("microg".equals(piece.id)
                    && lower.startsWith("microg-")
                    && lower.endsWith("-icon-arm64-v8a.apk")) return name;
            if ("hub".equals(piece.id)
                    && lower.startsWith("ad-shield-home-")) return name;
        }
        return null;
    }

    /** A ready-made "Download <piece>" button for a card or wizard step. */
    public static Button downloadButton(final Activity activity, final Piece piece) {
        Button button = new Button(activity);
        button.setText("Download " + piece.displayName);
        button.setAllCaps(false);
        button.setOnClickListener(v -> downloadAndInstall(activity, piece, button));
        return button;
    }

    public static void downloadAndInstall(final Activity activity, final Piece piece,
                                          final Button button) {
        synchronized (IN_FLIGHT) {
            if (IN_FLIGHT.contains(piece.id)) {
                Toast.makeText(activity, "That download is already running.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (!activity.getPackageManager().canRequestPackageInstalls()) {
            showInstallPermissionDialog(activity);
            return;
        }
        synchronized (IN_FLIGHT) {
            if (!IN_FLIGHT.add(piece.id)) return;
        }
        final String originalLabel = String.valueOf(button.getText());
        button.setEnabled(false);
        button.setText("Downloading…");
        new Thread(() -> {
            try {
                runDownload(activity, piece, button);
            } finally {
                synchronized (IN_FLIGHT) { IN_FLIGHT.remove(piece.id); }
                activity.runOnUiThread(() -> {
                    button.setEnabled(true);
                    button.setText(originalLabel);
                });
            }
        }).start();
    }

    private static void showInstallPermissionDialog(final Activity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("One-time permission needed")
                .setMessage("Android needs a one-time permission to let this app "
                        + "install the others. Tap \"Open settings\", turn on "
                        + "\"Allow from this source\", then come back and tap "
                        + "Download again.")
                .setPositiveButton("Open settings", (dialog, which) -> {
                    try {
                        Intent intent = new Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + Packages.HUB));
                        activity.startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(activity,
                                "Could not open that settings screen.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Not now", null)
                .show();
    }

    private static void runDownload(Activity activity, Piece piece, Button button) {
        // 1. Find the newest release and the right file in it.
        JSONObject asset;
        try {
            HttpURLConnection connection = open(
                    "https://api.github.com/repos/" + piece.repo + "/releases/latest");
            int code = connection.getResponseCode();
            if (code != 200) {
                connection.disconnect();
                showError(activity, piece,
                        "Could not check for the newest " + piece.displayName
                                + ". Please try again in a little while.");
                return;
            }
            String body = readAll(connection.getInputStream());
            connection.disconnect();
            JSONArray assets = new JSONObject(body).optJSONArray("assets");
            if (assets == null) assets = new JSONArray();
            List<String> names = new ArrayList<>();
            for (int i = 0; i < assets.length(); i++) {
                names.add(assets.getJSONObject(i).optString("name", ""));
            }
            String picked = pickAssetName(piece, names);
            if (picked == null) {
                showError(activity, piece,
                        "The newest " + piece.displayName + " release does not "
                                + "have a download file for this phone. "
                                + "Nothing was downloaded.");
                return;
            }
            asset = null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject candidate = assets.getJSONObject(i);
                if (picked.equals(candidate.optString("name", ""))) {
                    asset = candidate;
                    break;
                }
            }
            if (asset == null || asset.optString("browser_download_url", "").isEmpty()) {
                showError(activity, piece,
                        "Could not check for the newest " + piece.displayName
                                + ". Please try again in a little while.");
                return;
            }
        } catch (UnknownHostException e) {
            showError(activity, piece,
                    "No internet connection. Connect to the internet and tap "
                            + "Download again.");
            return;
        } catch (Exception e) {
            showError(activity, piece,
                    "Could not check for the newest " + piece.displayName
                            + ". Check your internet connection and try again.");
            return;
        }

        String downloadUrl = asset.optString("browser_download_url", "");
        long expectedSize = asset.optLong("size", 0);
        String digest = asset.optString("digest", "");
        String expectedSha = digest.startsWith("sha256:")
                ? digest.substring("sha256:".length()).toLowerCase(Locale.US) : "";
        String fileName = asset.optString("name", "download.apk")
                .replaceAll("[^A-Za-z0-9._-]", "_");

        // 2. Download the file into this app's cache, showing progress.
        File directory = new File(activity.getCacheDir(), "downloads");
        if (!directory.exists()) directory.mkdirs();
        File file = new File(directory, fileName);
        long downloaded;
        String actualSha;
        try {
            HttpURLConnection connection = open(downloadUrl);
            int code = connection.getResponseCode();
            if (code != 200) {
                connection.disconnect();
                showError(activity, piece,
                        "The " + piece.displayName + " download did not start. "
                                + "Please try again in a little while.");
                return;
            }
            long total = connection.getContentLengthLong();
            if (total <= 0) total = expectedSize;
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            downloaded = 0;
            long lastReported = -1;
            try (InputStream in = connection.getInputStream();
                 FileOutputStream out = new FileOutputStream(file)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    sha.update(buffer, 0, read);
                    downloaded += read;
                    long marker = total > 0 ? downloaded * 100 / total
                            : downloaded / 262144;
                    if (marker != lastReported) {
                        lastReported = marker;
                        reportProgress(activity, button, downloaded, total);
                    }
                }
            } finally {
                connection.disconnect();
            }
            actualSha = hex(sha.digest());
        } catch (UnknownHostException e) {
            deleteQuietly(file);
            showError(activity, piece,
                    "No internet connection. Connect to the internet and tap "
                            + "Download again.");
            return;
        } catch (Exception e) {
            deleteQuietly(file);
            showError(activity, piece,
                    "The " + piece.displayName + " download did not finish. "
                            + "Check your internet connection and tap Download "
                            + "again.");
            return;
        }

        // 3. Check the file before Android is asked to install anything.
        String problem = verify(activity, piece, file, downloaded,
                expectedSize, expectedSha, actualSha);
        if (problem != null) {
            deleteQuietly(file);
            showError(activity, piece, problem);
            return;
        }

        // 4. Hand the checked file to Android's installer. Android's own
        //    Install prompt is the gate; nothing installs silently.
        Uri uri = Uri.parse("content://" + AUTHORITY + "/downloads/"
                + Uri.encode(file.getName()));
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, APK_MIME);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setClipData(ClipData.newRawUri(piece.displayName, uri));
        activity.runOnUiThread(() -> {
            try {
                Toast.makeText(activity,
                        "Download finished. Android will ask you to install "
                                + piece.displayName + ".",
                        Toast.LENGTH_LONG).show();
                activity.startActivity(intent);
            } catch (Exception e) {
                showError(activity, piece,
                        "Android could not open the installer. Tap Download "
                                + "to try again.");
            }
        });
    }

    /** Returns a plain-words problem, or null when the file checks out. */
    private static String verify(Activity activity, Piece piece, File file,
                                 long downloaded, long expectedSize,
                                 String expectedSha, String actualSha) {
        if (expectedSize > 0 && downloaded != expectedSize) {
            return "The downloaded file was not complete, so it was deleted "
                    + "and not installed. Please tap Download again.";
        }
        if (!expectedSha.isEmpty() && !expectedSha.equals(actualSha)) {
            return "The downloaded file did not match its published "
                    + "fingerprint, so it was deleted and not installed. "
                    + "Please tap Download again.";
        }
        PackageManager manager = activity.getPackageManager();
        int flags = Build.VERSION.SDK_INT >= 28
                ? PackageManager.GET_SIGNING_CERTIFICATES
                : PackageManager.GET_SIGNATURES;
        PackageInfo archive;
        try {
            archive = manager.getPackageArchiveInfo(file.getAbsolutePath(), flags);
        } catch (Exception e) {
            archive = null;
        }
        boolean packageMatches = false;
        if (archive != null) {
            for (String expected : piece.expectedPackages) {
                if (expected.equals(archive.packageName)) packageMatches = true;
            }
        }
        if (!packageMatches) {
            return "The downloaded file is not the app it should be, so it "
                    + "was deleted and not installed.";
        }
        // Signing-key check for this app and Ad Shield, when the installed
        // key can be read. If it cannot be read, the package check above
        // still stands and the install is not blocked on this alone.
        if (piece.certReferencePackages.length > 0) {
            Set<String> downloadedCerts = certBytes(archive);
            if (!downloadedCerts.isEmpty()) {
                for (String reference : piece.certReferencePackages) {
                    Set<String> installedCerts;
                    try {
                        installedCerts = certBytes(
                                manager.getPackageInfo(reference, flags));
                    } catch (Exception e) {
                        continue;
                    }
                    if (installedCerts.isEmpty()) continue;
                    boolean sameKey = false;
                    for (String cert : downloadedCerts) {
                        if (installedCerts.contains(cert)) sameKey = true;
                    }
                    if (!sameKey) {
                        return "The downloaded file was not signed with the "
                                + "same key as the installed app, so it was "
                                + "deleted and not installed.";
                    }
                    break;
                }
            }
        }
        return null;
    }

    private static Set<String> certBytes(PackageInfo info) {
        Set<String> certs = new HashSet<>();
        if (info == null) return certs;
        try {
            Signature[] signatures = null;
            if (Build.VERSION.SDK_INT >= 28 && info.signingInfo != null) {
                signatures = info.signingInfo.getApkContentsSigners();
            }
            if (signatures == null) signatures = info.signatures;
            if (signatures != null) {
                for (Signature signature : signatures) {
                    if (signature != null) certs.add(hex(signature.toByteArray()));
                }
            }
        } catch (Exception ignored) { }
        return certs;
    }

    private static void reportProgress(final Activity activity, final Button button,
                                       final long downloaded, final long total) {
        final String label;
        double megabytes = downloaded / 1048576.0;
        if (total > 0) {
            long percent = Math.min(100, downloaded * 100 / total);
            label = String.format(Locale.US, "Downloading… %d%% (%.1f MB)",
                    percent, megabytes);
        } else {
            label = String.format(Locale.US, "Downloading… %.1f MB", megabytes);
        }
        activity.runOnUiThread(() -> button.setText(label));
    }

    private static void showError(final Activity activity, final Piece piece,
                                  final String message) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing()) return;
            new AlertDialog.Builder(activity)
                    .setTitle("Could not download " + piece.displayName)
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
        });
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection connection =
                (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", USER_AGENT);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        return connection;
    }

    private static String readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) out.write(buffer, 0, read);
            return out.toString("UTF-8");
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) out.append(String.format(Locale.US, "%02x", b));
        return out.toString();
    }

    private static void deleteQuietly(File file) {
        try { if (file != null && file.exists()) file.delete(); }
        catch (Exception ignored) { }
    }
}
