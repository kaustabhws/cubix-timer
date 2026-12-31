package com.aricneto.twistytimer.layout;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.NavigationColors;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.ThemeUtils;

/** A one-time tip, anchored to the count control once the puzzle picker has closed. */
public final class MultiBlindCountTip implements ViewTreeObserver.OnPreDrawListener {
    private static final String SEEN = "multiBlindCountTipSeen";
    private final View anchor;
    private final Runnable hide = this::dismiss;
    private PopupWindow popup;

    public MultiBlindCountTip(View anchor) {
        this.anchor = anchor;
        if (!Prefs.getPrefs().getBoolean(SEEN, false)) {
            anchor.getViewTreeObserver().addOnPreDrawListener(this);
        }
    }

    @Override
    public boolean onPreDraw() {
        if (anchor.isShown() && anchor.hasWindowFocus() && anchor.getWidth() > 0) {
            anchor.getViewTreeObserver().removeOnPreDrawListener(this);
            show();
        }
        return true;
    }

    private void show() {
        var context = anchor.getContext();
        var colors = new NavigationColors(context);
        var text = new TextView(context);
        text.setText(R.string.multi_count_tip);
        text.setTextColor(colors.foreground);
        text.setTextSize(14);
        int horizontal = ThemeUtils.dpToPix(context, 16);
        int vertical = ThemeUtils.dpToPix(context, 12);
        text.setPadding(horizontal, vertical, horizontal, vertical);
        text.setOnClickListener(v -> {
            dismiss();
            anchor.performClick();
        });

        int width = ThemeUtils.dpToPix(context, Math.min(240, context.getResources().getConfiguration().screenWidthDp - 32));
        popup = new PopupWindow(text, width, ViewGroup.LayoutParams.WRAP_CONTENT, false);
        popup.setBackgroundDrawable(NavigationColors.rounded(colors.surface, ThemeUtils.dpToPix(context, 14)));
        popup.setElevation(ThemeUtils.dpToPix(context, 8));
        popup.setOutsideTouchable(true);
        popup.showAsDropDown(anchor, 0, ThemeUtils.dpToPix(context, 8), Gravity.RIGHT);
        Prefs.getPrefs().edit().putBoolean(SEEN, true).apply();
        text.announceForAccessibility(text.getText());
        anchor.postDelayed(hide, 6500);
    }

    public void dismiss() {
        anchor.removeCallbacks(hide);
        if (popup != null) {
            popup.dismiss();
            popup = null;
        }
    }

    public void close() {
        dismiss();
        anchor.getViewTreeObserver().removeOnPreDrawListener(this);
    }
}
