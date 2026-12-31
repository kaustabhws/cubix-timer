package com.aricneto.twistytimer.layout;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.appcompat.widget.ListPopupWindow;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.TextViewCompat;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.ThemeUtils;

/** Anchored menu with a single panel for nested actions and a visible return row. */
public final class ActionMenu extends BaseAdapter {
    private final View anchor;
    private final ListPopupWindow popup;
    private final Menu root;
    private final int surface;
    private final int ink;
    private final int accent;
    private final java.util.Deque<Menu> parents = new java.util.ArrayDeque<>();
    private Menu current;
    private PopupMenu.OnMenuItemClickListener listener;

    public ActionMenu(View anchor, int menuId) {
        this(anchor, menuId, ThemeUtils.fetchAttrColor(anchor.getContext(), R.attr.colorActionBar));
    }

    public ActionMenu(View anchor, int menuId, int background) {
        this.anchor = anchor;
        Context context = anchor.getContext();
        PopupMenu model = new PopupMenu(context, anchor);
        model.inflate(menuId);
        root = model.getMenu();
        current = root;
        surface = ColorUtils.setAlphaComponent(background, 255);
        int themedText = ThemeUtils.fetchAttrColor(context, R.attr.colorActionBarText);
        int fallback = ColorUtils.calculateLuminance(surface) > 0.179 ? Color.BLACK : Color.WHITE;
        ink = ColorUtils.calculateContrast(themedText, surface) >= 4.5 ? themedText : fallback;
        int muted = ColorUtils.blendARGB(ink, surface, 0.16f);
        accent = ColorUtils.calculateContrast(muted, surface) >= 4.5 ? muted : ink;
        GradientDrawable card = new GradientDrawable();
        card.setColor(surface);
        card.setCornerRadius(dp(22));
        card.setStroke(dp(1), ColorUtils.setAlphaComponent(ink, 30));
        popup = new ListPopupWindow(context);
        popup.setAnchorView(anchor);
        popup.setDropDownGravity(Gravity.END);
        popup.setModal(true);
        popup.setBackgroundDrawable(card);
        popup.setWidth(
                Math.min(dp(260), context.getResources().getDisplayMetrics().widthPixels - dp(32)));
        popup.setAdapter(this);
        popup.setOnItemClickListener(
                (parent, row, position, id) -> {
                    MenuItem item = getItem(position);
                    if (item == null || item.hasSubMenu()) {
                        if (item == null) {
                            current = parents.pop();
                        } else {
                            // Sort groups select the ordering key before a direction is chosen.
                            listener.onMenuItemClick(item);
                            parents.push(current);
                            current = item.getSubMenu();
                        }
                        notifyDataSetChanged();
                        popup.getListView().setSelection(0);
                        return;
                    }
                    popup.dismiss();
                    listener.onMenuItemClick(item);
                });
    }

    public void setOnMenuItemClickListener(PopupMenu.OnMenuItemClickListener listener) {
        this.listener = listener;
    }

    public void show() {
        popup.show();
        android.widget.ListView list = popup.getListView();
        list.setDivider(null);
        list.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        list.setPadding(dp(8), dp(8), dp(8), dp(8));

        popup.show();
    }

    private int dp(int value) {
        return Math.round(value * anchor.getResources().getDisplayMetrics().density);
    }

    @Override
    public int getCount() {
        return current.size() + (current == root ? 0 : 1);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public MenuItem getItem(int position) {
        if (current == root) return current.getItem(position);
        return position == 0 ? null : current.getItem(position - 1);
    }

    @Override
    public View getView(int position, View recycled, ViewGroup parent) {
        TextView row = recycled == null ? new TextView(parent.getContext()) : (TextView) recycled;
        MenuItem item = getItem(position);
        boolean back = item == null;
        row.setText(back ? ((android.view.SubMenu) current).getItem().getTitle() : item.getTitle());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTextSize(back ? 14 : 16);
        row.setTextColor(back ? accent : ink);
        row.setTypeface(
                android.graphics.Typeface.create(
                        "sans-serif-medium", android.graphics.Typeface.NORMAL));
        row.setMinHeight(dp(52));
        row.setPaddingRelative(dp(14), dp(10), dp(14), dp(10));
        row.setCompoundDrawablePadding(dp(14));
        Drawable icon =
                back
                        ? anchor.getContext().getDrawable(R.drawable.ic_arrow_back_black_24dp)
                        : item.getIcon();
        Drawable arrow =
                !back && item.hasSubMenu()
                        ? anchor.getContext().getDrawable(R.drawable.menu_forward)
                        : null;
        row.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, arrow, null);
        TextViewCompat.setCompoundDrawableTintList(row, ColorStateList.valueOf(accent));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(14));
        row.setBackground(
                new RippleDrawable(
                        ColorStateList.valueOf(ColorUtils.setAlphaComponent(ink, 32)), null, mask));
        return row;
    }
}
