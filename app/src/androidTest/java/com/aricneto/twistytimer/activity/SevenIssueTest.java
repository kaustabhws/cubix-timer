package com.aricneto.twistytimer.activity;

import static org.junit.Assert.*;

import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager.widget.ViewPager;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.stats.*;
import com.aricneto.twistytimer.utils.Prefs;

import org.junit.Test;

import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/** Follow-up checks against a disposable emulator database. */
public class SevenIssueTest {
    private final boolean inspection = Prefs.getBoolean(R.string.pk_inspection_enabled, false);
    private final boolean backCancel =
            Prefs.getBoolean(R.string.pk_back_button_cancel_solve_enabled, false);
    private final boolean hold = Prefs.getBoolean(R.string.pk_hold_to_start_enabled, false);

    @org.junit.After
    public void restorePreferences() {
        Prefs.edit()
                .putBoolean(R.string.pk_inspection_enabled, inspection)
                .putBoolean(R.string.pk_back_button_cancel_solve_enabled, backCancel)
                .putBoolean(R.string.pk_hold_to_start_enabled, hold)
                .apply();
    }

    static Object get(Object o, String key) {
        try {
            Field f = o.getClass().getDeclaredField(key);
            f.setAccessible(true);
            return f.get(o);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static void call(Object o, String method) {
        try {
            Method m = o.getClass().getDeclaredMethod(method);
            m.setAccessible(true);
            m.invoke(o);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static Fragment find(FragmentManager fm, String name) {
        for (Fragment f : fm.getFragments()) {
            if (f.getClass().getSimpleName().equals(name)) return f;
            Fragment child = find(f.getChildFragmentManager(), name);
            if (child != null) return child;
        }
        return null;
    }

    static Fragment timer(MainActivity a) {
        return find(a.getSupportFragmentManager(), "TimerFragment");
    }

    static void waitUi() {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        SystemClock.sleep(700);
    }

    @Test
    public void editedBackup() {
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(
                    a -> {
                        var db = TwistyTimer.getDBHandler();
                        String category = "Dup" + System.nanoTime();
                        long date = System.currentTimeMillis();
                        int i = 0;
                        for (String scramble : new String[] {"R U", "R U", "U R"}) {
                            var solve =
                                    new Solve(12100, "333", category, date, scramble, 0, "", true);
                            assertEquals(i++ == 0 ? 1 : 0, db.addSolves(2, List.of(solve), null));
                        }
                    });
        }
    }

    @Test
    public void algorithmBackupRoundTripsMovesAndProgress() throws Exception {
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            Object[] export = new Object[1];
            File[] output = new File[1];
            screen.onActivity(
                    a -> {
                        try {
                            var db = TwistyTimer.getDBHandler();
                            assertNotNull(db.getAlgorithm(1));
                            db.updateAlgorithmAlg(1, "AUDIT_ALGORITHM \"quoted\"\nR U");
                            db.updateAlgorithmProgress(1, 73);
                            output[0] = new File(a.getCacheDir(), "audit-backup.txt");
                            Constructor<?> ctor =
                                    Class.forName(MainActivity.class.getName() + "$ExportSolves")
                                            .getDeclaredConstructors()[0];
                            ctor.setAccessible(true);
                            export[0] = ctor.newInstance(a, 2, Uri.fromFile(output[0]), null, null);
                            ((AsyncTask) export[0]).execute(new Void[0]);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
            assertEquals(true, ((AsyncTask) export[0]).get());
            waitUi();
            String body = new String(java.nio.file.Files.readAllBytes(output[0].toPath()));
            assertTrue(body.contains("AUDIT_ALGORITHM"));
            Object[] restore = new Object[1];
            screen.onActivity(
                    a -> {
                        try {
                            var db = TwistyTimer.getDBHandler();
                            db.updateAlgorithmAlg(1, "changed again");
                            db.updateAlgorithmProgress(1, 0);
                            Constructor<?> ctor =
                                    Class.forName(MainActivity.class.getName() + "$ImportSolves")
                                            .getDeclaredConstructors()[0];
                            ctor.setAccessible(true);
                            restore[0] =
                                    ctor.newInstance(a, 2, Uri.fromFile(output[0]), null, null);
                            ((AsyncTask) restore[0]).execute(new Void[0]);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
            ((AsyncTask) restore[0]).get();
            waitUi();
            var restored = TwistyTimer.getDBHandler().getAlgorithm(1);
            assertEquals("AUDIT_ALGORITHM \"quoted\"\nR U", restored.getAlgs());
            assertEquals(73, restored.getProgress());
        }
    }

    @Test
    public void rotateArchive() {
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            waitUi();
            screen.onActivity(
                    a -> {
                        var pager = (ViewPager) a.findViewById(R.id.pager);
                        pager.setCurrentItem(1, false);
                    });
            waitUi();
            screen.onActivity(
                    a -> {
                        a.findViewById(R.id.nav_button_history).performClick();
                        assertEquals(
                                true,
                                get(
                                        find(a.getSupportFragmentManager(), "TimerFragmentMain"),
                                        "history"));
                    });
            waitUi();
            screen.recreate();
            waitUi();
            screen.onActivity(
                    a -> {
                        var fm = a.getSupportFragmentManager();
                        assertEquals(true, get(find(fm, "TimerFragmentMain"), "history"));
                        assertEquals(true, get(find(fm, "TimerListFragment"), "history"));
                        assertEquals(true, get(find(fm, "TimerGraphFragment"), "history"));
                    });
        }
    }

    @Test
    public void trainerIsolation() {
        // The normal timer restores the last selected puzzle, including FTO.
        // Seed the regular event this isolation test compares with both trainer pages.
        String previousPuzzle = Prefs.getString(R.string.pk_last_used_puzzle, null);
        Prefs.edit().putString(R.string.pk_last_used_puzzle, "333").apply();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            SystemClock.sleep(3500);
            screen.onActivity(
                    a -> {
                        var fm = a.getSupportFragmentManager();
                        try {
                            Class<?> sub =
                                    Class.forName(
                                            "com.aricneto.twistytimer.puzzle.TrainerScrambler$TrainerSubset");
                            Class<?> type =
                                    Class.forName(
                                            "com.aricneto.twistytimer.fragment.TimerFragmentMain");
                            var factory =
                                    type.getMethod(
                                            "newInstance",
                                            String.class,
                                            String.class,
                                            String.class,
                                            sub);
                            for (String name : new String[] {"OLL", "PLL", "333"}) {
                                var main =
                                        (Fragment)
                                                factory.invoke(
                                                        null,
                                                        name,
                                                        "Normal",
                                                        name.equals("333")
                                                                ? "TIMER_MODE_TIMER"
                                                                : "TIMER_MODE_TRAINER",
                                                        Enum.valueOf(
                                                                (Class) sub,
                                                                name.equals("PLL")
                                                                        ? "PLL"
                                                                        : "OLL"));
                                fm.beginTransaction()
                                        .replace(
                                                R.id.main_activity_container, main, "fragment_main")
                                        .commitNow();
                                ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(1, false);
                                assertEquals(name, get(main, "currentPuzzle"));
                                assertEquals(
                                        name, get(find(fm, "TimerListFragment"), "currentPuzzle"));
                                Fragment timer = find(fm, "TimerFragment");
                                assertEquals(name, get(timer, "currentPuzzle"));
                                call(timer, "addNewSolve");
                                Solve solve = (Solve) get(timer, "currentSolve");
                                assertEquals(
                                        name,
                                        TwistyTimer.getDBHandler()
                                                .getSolve(solve.getId())
                                                .getPuzzle());
                            }
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        } finally {
            Prefs.edit().putString(R.string.pk_last_used_puzzle, previousPuzzle).apply();
        }
    }

    static void touch(View timer, int action, float x, float y) {
        long now = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(now, now, action, x, y, 0);
        timer.dispatchTouchEvent(e);
        e.recycle();
    }

    @Test
    public void inspectionBack() {
        Prefs.edit()
                .putBoolean(R.string.pk_inspection_enabled, true)
                .putBoolean(R.string.pk_back_button_cancel_solve_enabled, true)
                .apply();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            SystemClock.sleep(3500);
            screen.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        View v = (View) get(t, "startTimerLayout");
                        touch(v, 0, 25, 25);
                        touch(v, 1, 25, 25);
                        assertEquals(true, get(t, "countingDown"));
                    });
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            waitUi();
            screen.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        assertEquals(false, get(t, "countingDown"));
                        View v = (View) get(t, "startTimerLayout");
                        touch(v, 0, 25, 25);
                        touch(v, 1, 25, 25);
                    });
            SystemClock.sleep(15300);
            screen.onActivity(a -> assertEquals(1, get(timer(a), "currentPenalty")));
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            SystemClock.sleep(2500);
            screen.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        assertEquals(0, get(t, "currentPenalty"));
                        assertNull(get(t, "currentSolve"));
                    });
        } finally {
            Prefs.edit().putBoolean(R.string.pk_inspection_enabled, false).apply();
        }
    }

    @Test
    public void scrambleZoom() {
        Prefs.edit()
                .putBoolean(R.string.pk_inspection_enabled, false)
                .putBoolean(R.string.pk_hold_to_start_enabled, false)
                .apply();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            SystemClock.sleep(3800);
            screen.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        View root = t.requireView();
                        View thumb = (View) get(t, "scrambleImg");
                        assertTrue(thumb.isShown());
                        assertEquals(false, get(t, "isLocked"));
                        thumb.performClick();
                        int[] pos = new int[2], offset = new int[2];
                        View target = (View) get(t, "startTimerLayout");
                        target.getLocationOnScreen(pos);
                        root.getLocationOnScreen(offset);
                        float x = pos[0] - offset[0] + target.getWidth() / 2f,
                                y = pos[1] - offset[1] + target.getHeight() / 2f;
                        touch(root, 0, x, y);
                        touch(root, 1, x, y);
                        assertTrue(((View) get(t, "expandedImageView")).isShown());
                        assertEquals(false, get(t, "isRunning"));
                    });
        }
    }
}
