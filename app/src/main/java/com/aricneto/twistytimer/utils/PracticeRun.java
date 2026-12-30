package com.aricneto.twistytimer.utils;

import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import com.aricneto.twistytimer.layout.ChronometerMilli;
import java.util.ArrayList;
import java.util.List;

/** A single manual solve, including optional split points and pause intervals. */
public final class PracticeRun {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Long> splits = new ArrayList<>();
    private int stages;
    private boolean paused;
    private int interval;
    private ToneGenerator click;
    private final Runnable beat = new Runnable() {
        @Override public void run() {
            if (click == null || paused) return;
            click.startTone(ToneGenerator.TONE_PROP_BEEP, 35);
            handler.postDelayed(this, interval);
        }
    };

    private int number(String key, int fallback, int max) {
        try {
            String value = Prefs.getPrefs().getString(key, "");
            if (value.isEmpty()) return fallback;
            int n = Integer.parseInt(value);
            return n >= fallback && n <= max ? n : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void clear() {
        stop();
        splits.clear();
    }

    public void start() {
        clear();
        stages = number("stages", 1, 99);
        int tempo = number("tempo", 0, 300);
        if (tempo > 0) {
            interval = 60000 / tempo;
            try {
                click = new ToneGenerator(AudioManager.STREAM_MUSIC, 55);
                handler.post(beat);
            } catch (RuntimeException unavailable) {
                android.util.Log.w("PracticeRun", "Audio unavailable", unavailable);
            }
        }
    }

    public boolean onTap(ChronometerMilli timer) {
        if (paused) {
            toggle(timer);
            return true;
        }
        if (splits.size() + 1 >= stages) return false;
        splits.add(timer.getElapsedTime());
        timer.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
        return true;
    }

    public boolean isPaused() {
        return paused;
    }

    public void toggle(ChronometerMilli timer) {
        paused = !paused;
        if (paused) {
            timer.stop();
            handler.removeCallbacks(beat);
            timer.setText(com.aricneto.twistify.R.string.practice_paused);
        } else {
            timer.start();
            handler.post(beat);
        }
    }

    public String summary(long elapsed) {
        if (splits.isEmpty()) return "";
        StringBuilder result = new StringBuilder("Splits (ms): ");
        long previous = 0;
        for (long split : splits) {
            result.append(split - previous).append(" / ");
            previous = split;
        }
        return result.append(elapsed - previous).toString();
    }

    public void stop() {
        handler.removeCallbacks(beat);
        if (click != null) click.release();
        click = null;
        paused = false;
    }
}
