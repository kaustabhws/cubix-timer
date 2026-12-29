package com.aricneto.twistytimer.fragment.dialog;

import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.OneShotPreDrawListener;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.tiltingsheet.TiltSheetConfig;
import com.tiltingsheet.view.TiltBottomSheetDialogFragment;
import com.tiltingsheet.view.TiltableHost;

/** Starts the stock RecessedSheet host animation alongside the panel's entrance. */
public abstract class SynchronizedRecessedSheet extends TiltBottomSheetDialogFragment {
    private boolean preparingLayout;
    private OneShotPreDrawListener entrance;
    private View panel;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        // The library configures dragging and dismissal immediately. Start opening after layout,
        // when the panel can move from below the window on the same frame as the host.
        preparingLayout = true;
        try {
            super.onViewCreated(view, state);
        } finally {
            preparingLayout = false;
        }

        BottomSheetDialog dialog = (BottomSheetDialog) requireDialog();
        panel = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (panel != null) {
            entrance = OneShotPreDrawListener.add(panel, () -> startEntrance(dialog.getBehavior()));
        }
    }

    @Nullable
    @Override
    protected TiltableHost findParentTiltHost() {
        return preparingLayout ? null : super.findParentTiltHost();
    }

    private void startEntrance(BottomSheetBehavior<?> behavior) {
        TiltSheetConfig preset = getTiltConfig();
        View decor = requireDialog().getWindow().getDecorView();
        int[] panelLocation = new int[2];
        int[] windowLocation = new int[2];
        panel.getLocationInWindow(panelLocation);
        decor.getLocationInWindow(windowLocation);
        panel.setTranslationY(decor.getHeight() + windowLocation[1] - panelLocation[1]);

        boolean draggable = behavior.isDraggable();
        behavior.setDraggable(false);
        TiltableHost host = findParentTiltHost();
        if (host != null) host.animateSheetScale(preset.getTargetScale());

        panel.animate()
                .translationY(0f)
                .setStartDelay(preset.getAnimationDelayMs())
                .setDuration(preset.getAnimationDurationMs())
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> behavior.setDraggable(draggable))
                .start();
    }

    @Override
    public void onDestroyView() {
        if (entrance != null) {
            entrance.removeListener();
            entrance = null;
        }
        if (panel != null) {
            panel.animate().cancel();
            panel = null;
        }
        super.onDestroyView();
    }
}
