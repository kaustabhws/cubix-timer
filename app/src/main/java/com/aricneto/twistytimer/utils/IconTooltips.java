package com.aricneto.twistytimer.utils;

import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.widget.TooltipCompat;

/** Backports XML tooltip labels on the Android versions before native tooltips. */
public final class IconTooltips {
    private IconTooltips() {}

    public static void install(View root) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return;
        if (root.getContentDescription() != null && !root.isLongClickable()) {
            TooltipCompat.setTooltipText(root, root.getContentDescription());
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) install(group.getChildAt(i));
        }
    }
}
