package com.aricneto.twistytimer.fragment.dialog;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatSeekBar;

import java.util.Locale;
import java.util.function.IntConsumer;

/** RGB controls and a hexadecimal preview for a puzzle face. */
final class ColorPickerDialog {
    private ColorPickerDialog() {}

    static void show(Context context, int initialColor, IntConsumer onSelected) {
        int[] rgb = {Color.red(initialColor), Color.green(initialColor), Color.blue(initialColor)};
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        int spacing = Math.round(16 * context.getResources().getDisplayMetrics().density);
        panel.setPadding(spacing, spacing, spacing, spacing);

        TextView preview = new TextView(context);
        preview.setGravity(Gravity.CENTER);
        preview.setTextSize(20);
        preview.setPadding(0, spacing, 0, spacing);
        panel.addView(preview);
        updatePreview(preview, rgb);

        String[] channels = {"R", "G", "B"};
        for (int i = 0; i < rgb.length; i++) {
            int channel = i;
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = new TextView(context);
            label.setText(channels[i]);
            label.setMinWidth(spacing * 2);
            row.addView(label);
            SeekBar slider = new AppCompatSeekBar(context);
            slider.setContentDescription(channels[i]);
            slider.setMax(255);
            slider.setProgress(rgb[i]);
            slider.setMinimumHeight(spacing * 3);
            slider.setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onStartTrackingTouch(SeekBar bar) {}

                        @Override
                        public void onStopTrackingTouch(SeekBar bar) {}

                        @Override
                        public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                            rgb[channel] = value;
                            updatePreview(preview, rgb);
                        }
                    });
            row.addView(
                    slider,
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            panel.addView(row);
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(panel);
        AlertDialog picker =
                new AlertDialog.Builder(context)
                        .setView(scroll)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(
                                android.R.string.ok,
                                (dialog, which) ->
                                        onSelected.accept(Color.rgb(rgb[0], rgb[1], rgb[2])))
                        .show();
        com.aricneto.twistytimer.utils.DialogDepth.attach(picker);
    }

    private static void updatePreview(TextView preview, int[] rgb) {
        int color = Color.rgb(rgb[0], rgb[1], rgb[2]);
        preview.setBackgroundColor(color);
        preview.setTextColor(
                androidx.core.graphics.ColorUtils.calculateLuminance(color) > 0.179
                        ? Color.BLACK
                        : Color.WHITE);
        preview.setText(String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF));
    }
}
