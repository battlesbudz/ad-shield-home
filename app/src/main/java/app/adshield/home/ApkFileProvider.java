package app.adshield.home;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/**
 * Serves downloaded APK files to Android's installer.
 *
 * There is no AndroidX in this app, so this is a minimal stand-in for
 * FileProvider: it only ever serves files inside this app's
 * cache/downloads folder, read-only, and only to whoever holds a granted
 * content URI for one exact file.
 */
public class ApkFileProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        if (!"r".equals(mode) && !"rb".equals(mode)) {
            throw new FileNotFoundException("read only");
        }
        File file = resolve(uri);
        if (file == null || !file.isFile()) {
            throw new FileNotFoundException(String.valueOf(uri));
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) { return Installer.APK_MIME; }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        File file = resolve(uri);
        if (file != null && file.isFile()) {
            cursor.addRow(new Object[]{file.getName(), file.length()});
        }
        return cursor;
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int update(Uri uri, ContentValues values, String selection,
                                String[] selectionArgs) { return 0; }
    @Override public int delete(Uri uri, String selection,
                                String[] selectionArgs) { return 0; }

    /** Maps a content URI to a file, refusing anything outside downloads. */
    private File resolve(Uri uri) {
        if (uri == null || getContext() == null) return null;
        String name = uri.getLastPathSegment();
        if (name == null || name.isEmpty() || name.contains("/")
                || name.contains("\\") || ".".equals(name) || "..".equals(name)) {
            return null;
        }
        try {
            File directory = new File(getContext().getCacheDir(), "downloads");
            File file = new File(directory, name);
            String directoryPath = directory.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            if (!filePath.startsWith(directoryPath + File.separator)) return null;
            return file;
        } catch (Exception e) {
            return null;
        }
    }
}
