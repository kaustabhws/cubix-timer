package com.aricneto.twistytimer.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Small, reusable backdrop for devices without hardware render effects. */
public final class BlurSnapshot {
    private BlurSnapshot() {}

    public static BitmapDrawable capture(View content, Drawable surface, float sampleDp) {
        float sampleSize = sampleDp * content.getResources().getDisplayMetrics().density;
        int width = Math.max(1, Math.round(content.getWidth() / sampleSize));
        int height = Math.max(1, Math.round(content.getHeight() / sampleSize));
        Bitmap image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.scale(width / (float) content.getWidth(), height / (float) content.getHeight());
        if (surface != null) surface.draw(canvas);
        content.draw(canvas);
        blurPixels(image);

        BitmapDrawable drawable = new BitmapDrawable(content.getResources(), image);
        drawable.setFilterBitmap(true);
        drawable.setBounds(0, 0, content.getWidth(), content.getHeight());
        return drawable;
    }

    private static void blurPixels(Bitmap image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] source = new int[width * height];
        int[] output = new int[source.length];
        image.getPixels(source, 0, width, 0, 0, width, height);
        // Average nearby samples in the downscaled image. The small bitmap is reused until close.
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = 0, g = 0, b = 0, count = 0;
                for (int row = Math.max(0, y - 2); row <= Math.min(height - 1, y + 2); row++) {
                    for (int col = Math.max(0, x - 2); col <= Math.min(width - 1, x + 2); col++) {
                        int color = source[row * width + col];
                        r += Color.red(color);
                        g += Color.green(color);
                        b += Color.blue(color);
                        count++;
                    }
                }
                output[y * width + x] = Color.rgb(r / count, g / count, b / count);
            }
        }
        image.setPixels(output, 0, width, 0, 0, width, height);
    }
}
