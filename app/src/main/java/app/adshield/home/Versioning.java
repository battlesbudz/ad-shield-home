package app.adshield.home;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small dependency-free helpers for release tags and dotted numeric versions. */
public final class Versioning {
    private static final Pattern TAG = Pattern.compile("\\\"tag_name\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private Versioning() {}

    public static String normalizeTag(String tag) {
        if (tag == null) return "";
        String value = tag.trim();
        return value.startsWith("v") || value.startsWith("V") ? value.substring(1) : value;
    }

    public static int compare(String a, String b) {
        String[] left = normalizeTag(a).split("\\."), right = normalizeTag(b).split("\\.");
        int n = Math.max(left.length, right.length);
        for (int i = 0; i < n; i++) {
            long x = number(i < left.length ? left[i] : "0"), y = number(i < right.length ? right[i] : "0");
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    private static long number(String s) {
        String digits = s.replaceAll("[^0-9].*$", "");
        try { return digits.isEmpty() ? 0 : Long.parseLong(digits); } catch (NumberFormatException e) { return 0; }
    }

    public static String parseTag(String json) {
        if (json == null) return "";
        Matcher m = TAG.matcher(json);
        return m.find() ? normalizeTag(m.group(1)) : "";
    }

    public static String parseHtmlUrl(String json) {
        if (json == null) return "";
        Matcher m = Pattern.compile("\\\"html_url\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }
}
