package com.aricneto.twistytimer.layout;

import android.content.Context;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.RequiresApi;
import androidx.drawerlayout.widget.DrawerLayout;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.BlurSnapshot;

/** Full-width drawer that keeps its navigation foreground sharp over the blurred screen. */
public final class FullScreenDrawerLayout extends DrawerLayout {
    private BitmapDrawable blurredSnapshot;
    private float progress;

    public FullScreenDrawerLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setDrawerElevation(0);
        setScrimColor(Color.TRANSPARENT);
        addDrawerListener(new SimpleDrawerListener() {
            @Override
            public void onDrawerSlide(View drawer, float slideOffset) {
                transition(drawer, slideOffset);
            }

            @Override
            public void onDrawerOpened(View drawer) {
                transition(drawer, 1f);
            }

            @Override
            public void onDrawerClosed(View drawer) {
                transition(drawer, 0f);
            }
        });
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        // DrawerLayout normally leaves a strip of the underlying screen alongside the drawer.
        View drawer = findViewById(R.id.navigation);
        drawer.getLayoutParams().width = MeasureSpec.getSize(widthSpec);
        super.onMeasure(widthSpec, heightSpec);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        View drawer = findViewById(R.id.navigation);
        float distance = getLayoutDirection() == LAYOUT_DIRECTION_RTL
                ? drawer.getLeft() : -drawer.getLeft();
        transition(drawer, 1f - distance / Math.max(1, drawer.getWidth()));
    }

    @Override
    protected void onDetachedFromWindow() {
        transition(findViewById(R.id.navigation), 0f);
        super.onDetachedFromWindow();
    }

    private void transition(View drawer, float offset) {
        float fraction = Math.max(0f, Math.min(1f, offset));
        // Keep DrawerLayout's original drag distance and edge hit testing.
        float direction = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -1f : 1f;
        drawer.setTranslationX(direction * drawer.getWidth() * (1f - fraction) * 0.87f);
        float focus = Math.max(0f, (fraction - 0.18f) / 0.82f);
        drawer.setAlpha(focus);
        if (progress == fraction) return;
        View content = findViewById(R.id.main_activity_container);
        if (content.getWidth() == 0 || content.getHeight() == 0) return;
        progress = fraction;
        float blur = Math.min(1f, fraction * 1.5f);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && content.isHardwareAccelerated()) {
            applyRenderBlur(content, 28f * blur);
            View links = ((ViewGroup) drawer).getChildAt(0);
            applyRenderBlur(links, focus > 0f ? 12f * (1f - focus) : 0f);
        } else if (fraction > 0f) {
            if (blurredSnapshot == null) {
                blurredSnapshot = BlurSnapshot.capture(content, getBackground(), 9f);
                content.getOverlay().add(blurredSnapshot);
            }
            blurredSnapshot.setAlpha(Math.round(255 * blur));
        } else if (blurredSnapshot != null) {
            content.getOverlay().remove(blurredSnapshot);
            blurredSnapshot = null;
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private void applyRenderBlur(View content, float dp) {
        float radius = dp * getResources().getDisplayMetrics().density;
        content.setRenderEffect(radius > 0 ? RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) : null);
    }
}
