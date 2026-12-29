package com.aricneto.twistytimer.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

import androidx.core.graphics.ColorUtils;

import com.aricneto.twistify.R;

/** Theme-derived colors for navigation surfaces and selection indicators. */
public final class NavigationColors {
    public final int surface;
    public final int accent;
    public final int foreground;
    public final int onAccent;

    public NavigationColors(Context context) {
        int base = ColorUtils.setAlphaComponent(
                ThemeUtils.fetchAttrColor(context, androidx.appcompat.R.attr.colorPrimary), 255);
        int text = ThemeUtils.fetchAttrColor(context, R.attr.colorTimerText);
        boolean dark = ColorUtils.calculateLuminance(base) < 0.38;
        int neutral = dark ? 0xff151620 : 0xfffaf9ff;
        surface = ColorUtils.blendARGB(neutral, base, 0.20f);
        foreground = readable(surface, text);

        // Mix with readable text to lift the selection out of the theme-tinted backdrop.
        accent = ColorUtils.blendARGB(surface, ColorUtils.compositeColors(foreground, surface),
                dark ? 0.29f : 0.18f);
        onAccent = readable(accent, foreground);
    }

    public static int readable(int background, int preferred) {
        if (ColorUtils.calculateContrast(preferred, background) >= 4.5) return preferred;
        return ColorUtils.calculateContrast(Color.WHITE, background)
                        >= ColorUtils.calculateContrast(Color.BLACK, background)
                ? Color.WHITE
                : Color.BLACK;
    }

    public static GradientDrawable rounded(int color, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }
}
