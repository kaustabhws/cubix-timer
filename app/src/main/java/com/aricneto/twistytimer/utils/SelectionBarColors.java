package com.aricneto.twistytimer.utils;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.ColorUtils;

/** Native selection bars can use a light context even over a dark timer. */
public final class SelectionBarColors {
    private SelectionBarColors() {}

    public static int background(View decor) {
        View bar = findContextBar(decor);
        if (bar != null && bar.getBackground() instanceof ColorDrawable fill) {
            return ColorUtils.compositeColors(fill.getColor(), Color.WHITE);
        }
        return Color.WHITE;
    }

    private static View findContextBar(View view) {
        if (view.getClass().getSimpleName().equals("ActionBarContextView")) return view;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findContextBar(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    public static boolean useDarkIcons(int color) {
        return ColorUtils.calculateContrast(Color.BLACK, color)
                >= ColorUtils.calculateContrast(Color.WHITE, color);
    }
}
