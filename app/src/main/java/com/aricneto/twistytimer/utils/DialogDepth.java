package com.aricneto.twistytimer.utils;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.view.animation.AnimationUtils;

import com.aricneto.twistify.R;

/** Tracks stacked modal windows so only the last dismissal restores the host. */
public final class DialogDepth implements View.OnAttachStateChangeListener {
    private final View scene;
    private int count;
    private BitmapDrawable snapshot;
    private final Runnable restore = this::clearBlur;

    private DialogDepth(View scene) {
        this.scene = scene;
    }

    public static void attach(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) return;
        View panel = window.getDecorView();
        if (panel.getTag(R.id.dialog_depth) != null) return;
        Context context = dialog.getContext();
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            context = ((ContextWrapper) context).getBaseContext();
        }
        if (!(context instanceof Activity activity)) return;
        View scene = activity.findViewById(android.R.id.content);
        if (scene == null) return;
        window.setWindowAnimations(R.style.ModalWindowMotion);
        // A dialog can be dismissed before its first frame. Count only attached windows.
        panel.setTag(R.id.dialog_depth, scene);
        if (panel.isAttachedToWindow()) {
            track(scene, panel);
        } else {
            panel.addOnAttachStateChangeListener(
                    new View.OnAttachStateChangeListener() {
                        @Override
                        public void onViewAttachedToWindow(View view) {
                            view.removeOnAttachStateChangeListener(this);
                            track(scene, view);
                        }

                        @Override
                        public void onViewDetachedFromWindow(View view) {}
                    });
        }
    }

    private static void track(View scene, View panel) {
        DialogDepth depth = (DialogDepth) scene.getTag(R.id.dialog_depth);
        if (depth == null) {
            depth = new DialogDepth(scene);
            scene.setTag(R.id.dialog_depth, depth);
        }
        panel.addOnAttachStateChangeListener(depth);
        depth.onViewAttachedToWindow(panel);
    }

    @Override
    public void onViewAttachedToWindow(View panel) {
        scene.removeCallbacks(restore);
        if (++count != 1 || snapshot != null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && scene.isHardwareAccelerated()) {
            float radius = 12f * scene.getResources().getDisplayMetrics().density;
            scene.setRenderEffect(
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        } else if (scene.getWidth() > 0 && scene.getHeight() > 0) {
            snapshot = BlurSnapshot.capture(scene, null, 5f);
            scene.getOverlay().add(snapshot);
        }
    }

    @Override
    public void onViewDetachedFromWindow(View panel) {
        panel.removeOnAttachStateChangeListener(this);
        panel.setTag(R.id.dialog_depth, null);
        if (--count != 0) return;
        // The decor detaches before WindowManager finishes drawing its exit animation.
        long duration =
                AnimationUtils.loadAnimation(scene.getContext(), R.anim.modal_exit).getDuration();
        float speed =
                Settings.Global.getFloat(
                        scene.getContext().getContentResolver(),
                        Settings.Global.WINDOW_ANIMATION_SCALE,
                        1f);
        scene.postDelayed(restore, Math.round(duration * speed));
    }

    private void clearBlur() {
        if (count != 0) return;
        scene.setTag(R.id.dialog_depth, null);
        if (snapshot != null) {
            scene.getOverlay().remove(snapshot);
            snapshot = null;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            scene.setRenderEffect(null);
        }
    }
}
