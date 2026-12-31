package com.aricneto.twistytimer.puzzle;

import android.net.Uri;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.ScrambleGenerator;

public final class ScrambleQueue {
    private static final String LINK_SCHEME = "cubixtimer";
    private static final String LEGACY_LINK_SCHEME = "tickytimer";

    private ScrambleQueue() {}

    public static String link(String type, String moves) {
        return new Uri.Builder().scheme(LINK_SCHEME).authority("scramble")
                .appendPath(type).appendQueryParameter("moves", moves).build().toString();
    }

    public static String validate(Uri uri) {
        if (uri == null) return null;
        String scheme = uri.getScheme();
        if ((!LINK_SCHEME.equals(scheme) && !LEGACY_LINK_SCHEME.equals(scheme))
                || !"scramble".equals(uri.getHost())
                || uri.getPathSegments().size() != 1) return null;
        String type = uri.getLastPathSegment();
        String moves = uri.getQueryParameter("moves");
        if (!PuzzleUtils.isSupportedPuzzle(type) || PracticeEvents.needsSetup(type) || moves == null || moves.length() > 2048
                || moves.trim().isEmpty() || moves.contains("\n")) return null;
        try {
            new ScrambleGenerator(type).getPuzzle().getSolvedState().applyAlgorithm(moves);
            return moves;
        } catch (Exception invalid) {
            return null;
        }
    }

    private static String key(String type, String category) {
        return "queue." + type + "." + category;
    }

    public static synchronized void replace(String type, String category, String text) {
        Prefs.getPrefs().edit().putString(key(type, category), text.trim()).apply();
    }

    public static synchronized String take(String type, String category) {
        String text = Prefs.getPrefs().getString(key(type, category), "");
        if (text.isEmpty()) return null;
        int count = PracticeEvents.count(type, category);
        String[] entries = text.split("\\s*\\n\\s*", count + 1);
        if (entries.length < count) return null;
        replace(type, category, entries.length > count ? entries[count] : "");
        return android.text.TextUtils.join("\n", java.util.Arrays.copyOf(entries, count));
    }
}
