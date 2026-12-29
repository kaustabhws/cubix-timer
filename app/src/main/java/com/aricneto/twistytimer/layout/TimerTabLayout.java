package com.aricneto.twistytimer.layout;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.animation.PathInterpolator;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.appcompat.widget.AppCompatImageButton;
import androidx.appcompat.widget.TooltipCompat;
import androidx.core.graphics.ColorUtils;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.NavigationColors;
import com.aricneto.twistytimer.utils.ThemeUtils;

import java.util.function.IntConsumer;

/** Icon-only destinations arranged directly on the timer background. */
public final class TimerTabLayout extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int indicatorColor;
    private final int inactiveColor;
    private final int activeColor;
    private final int[] outlineIcons = {
            R.drawable.ic_outline_timer_24px, R.drawable.ic_outline_list_alt_24px,
            R.drawable.ic_navigation_statistics
    };
    private final int[] activeIcons = {
            R.drawable.ic_navigation_timer_filled, R.drawable.ic_navigation_solves_filled,
            R.drawable.ic_navigation_statistics_filled
    };
    private int currentPage;
    private final ValueAnimator slide = new ValueAnimator();
    private float pillPosition;

    public TimerTabLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        int background = ColorUtils.setAlphaComponent(
                ThemeUtils.fetchAttrColor(context, R.attr.colorMainGradientEnd), 255);
        int preferredText = ColorUtils.compositeColors(
                ThemeUtils.fetchAttrColor(context, R.attr.colorTimerText), background);
        int foreground = NavigationColors.readable(background, preferredText);
        indicatorColor = ColorUtils.blendARGB(background, foreground, 0.27f);
        activeColor = NavigationColors.readable(indicatorColor, foreground);
        int muted = ColorUtils.blendARGB(background, foreground, 0.76f);
        inactiveColor = ColorUtils.calculateContrast(muted, background) >= 3.2
                ? muted : foreground;
        setWillNotDraw(false);
        setOrientation(HORIZONTAL);
        setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setCollectionInfo(AccessibilityNodeInfo.CollectionInfo.obtain(
                        1, getChildCount(), false, AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE));
            }
        });
        setPaddingRelative(dp(16), 0, dp(16), 0);
        slide.setDuration(260);
        slide.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
        slide.addUpdateListener(animation -> {
            pillPosition = (float) animation.getAnimatedValue();
            invalidate();
        });
        addTab(R.string.drawer_title_timer);
        addTab(R.string.nav_solves);
        addTab(R.string.nav_statistics);
        updateSelection(false);
    }

    private void addTab(int label) {
        AppCompatImageButton button = new AppCompatImageButton(getContext());
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(0, dp(11), 0, dp(11));
        button.setContentDescription(getContext().getText(label));
        TooltipCompat.setTooltipText(button, button.getContentDescription());
        button.setBackground(null);
        addView(button, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
    }

    public void setOnTabSelected(IntConsumer onSelected) {
        for (int i = 0; i < getChildCount(); i++) {
            final int position = i;
            getChildAt(i).setOnClickListener(view -> onSelected.accept(position));
        }
    }

    public void select(int position, boolean animate) {
        currentPage = position;
        updateSelection(animate);
    }

    private void updateSelection(boolean animate) {
        int position = currentPage;
        for (int i = 0; i < getChildCount(); i++) {
            AppCompatImageButton tab = (AppCompatImageButton) getChildAt(i);
            boolean selected = i == position;
            tab.setSelected(selected);
            tab.setImageResource(selected ? activeIcons[i] : outlineIcons[i]);
            tab.setImageTintList(ColorStateList.valueOf(selected ? activeColor : inactiveColor));
        }
        // The tint changes with the selected page, and only the indicator moves.
        slide.cancel();
        if (animate && isLaidOut()) {
            slide.setFloatValues(pillPosition, position);
            slide.start();
        } else {
            pillPosition = position;
            invalidate();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).setEnabled(enabled);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float slot = (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) getChildCount();
        float index = getLayoutDirection() == LAYOUT_DIRECTION_RTL
                ? getChildCount() - 1 - pillPosition : pillPosition;
        float width = Math.min(dp(64), slot - dp(8));
        float left = getPaddingLeft() + (index + 0.5f) * slot - width / 2f;
        float top = (getHeight() - dp(34)) / 2f;
        paint.setColor(indicatorColor);
        canvas.drawRoundRect(left, top, left + width, top + dp(34), dp(17), dp(17), paint);
    }

    @Override
    protected void onDetachedFromWindow() {
        slide.cancel();
        super.onDetachedFromWindow();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
