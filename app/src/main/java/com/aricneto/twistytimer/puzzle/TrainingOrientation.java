package com.aricneto.twistytimer.puzzle;

import android.content.SharedPreferences;
import com.aricneto.twistytimer.utils.Prefs;

/** Face order is up, right, front, down, left, back. Opposites are three apart. */
public final class TrainingOrientation {
    public static final String FACES = "WRGYOB";
    private static final String KEY = "training.orientation";
    private static final String REFERENCE = "YRBWOG";
    public final char top;
    public final char front;
    private final String faces;

    public TrainingOrientation(char top, char front) {
        int u = FACES.indexOf(top);
        int f = FACES.indexOf(front);
        if (u < 0 || f < 0 || u % 3 == f % 3) throw new IllegalArgumentException();
        this.top = top;
        this.front = front;
        // Right = up cross front in the right-handed (up, right, front) basis.
        int axis = 3 - u % 3 - f % 3;
        boolean negative = ((u + 2) % 3 != f % 3) ^ (u >= 3) ^ (f >= 3);
        String visible = "" + top + FACES.charAt(axis + (negative ? 3 : 0)) + front;
        faces = visible + opposite(top) + opposite(visible.charAt(1)) + opposite(front);
    }

    public static char opposite(char face) {
        return FACES.charAt((FACES.indexOf(face) + 3) % 6);
    }

    public static TrainingOrientation read(SharedPreferences prefs) {
        String pair = prefs.getString(KEY, "YB");
        if (pair.length() != 2 || FACES.indexOf(pair.charAt(0)) < 0 || FACES.indexOf(pair.charAt(1)) < 0
                || FACES.indexOf(pair.charAt(0)) % 3 == FACES.indexOf(pair.charAt(1)) % 3)
            return new TrainingOrientation('Y', 'B');
        return new TrainingOrientation(pair.charAt(0), pair.charAt(1));
    }

    public void save() {
        Prefs.getPrefs().edit().putString(KEY, "" + top + front).apply();
    }

    public String diagram(String state) {
        StringBuilder result = new StringBuilder();
        for (char sticker : state.toCharArray()) {
            int index = REFERENCE.indexOf(sticker);
            result.append(index < 0 ? sticker : faces.charAt(index));
        }
        return result.toString();
    }

    public String scheme(String[] palette) {
        StringBuilder scheme = new StringBuilder();
        for (int face : new int[]{5, 3, 2, 4, 1, 0}) {
            if (scheme.length() > 0) scheme.append(',');
            scheme.append(palette[FACES.indexOf(faces.charAt(face))]);
        }
        return scheme.toString();
    }
}
