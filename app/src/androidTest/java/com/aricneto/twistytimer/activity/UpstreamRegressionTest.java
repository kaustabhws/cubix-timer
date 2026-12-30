package com.aricneto.twistytimer.activity;

import static org.junit.Assert.*;

import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.*;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager.widget.ViewPager;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.stats.*;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.TTIntent;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.LineData;

import org.junit.Test;

import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/** Emulator-only probes for solve, backup and navigation regressions. Run with disposable data. */
public class UpstreamRegressionTest {
    private final boolean priorInspection = Prefs.getBoolean(R.string.pk_inspection_enabled, false);

    @org.junit.After
    public void restoreInspection() {
        Prefs.edit().putBoolean(R.string.pk_inspection_enabled, priorInspection).apply();
    }

    static void changed() {
        TTIntent.broadcast(TTIntent.CATEGORY_TIME_DATA_CHANGES, TTIntent.ACTION_TIMES_MODIFIED);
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
    public void chartOptionsRequireSingleFingerHold() {
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity ->
                    ((ViewPager) activity.findViewById(R.id.pager)).setCurrentItem(2, false));
            waitUi();
            screen.onActivity(activity -> {
                View chart = activity.findViewById(R.id.linechart);
                long now = SystemClock.uptimeMillis();
                chartTouch(chart, now, MotionEvent.ACTION_DOWN, 1);
                chartTouch(chart, now, MotionEvent.ACTION_POINTER_DOWN |
                        (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), 2);
            });
            SystemClock.sleep(ViewConfiguration.getLongPressTimeout() + 250);
            screen.onActivity(activity -> {
                View chart = activity.findViewById(R.id.linechart);
                assertTrue(chart.hasWindowFocus());
                long now = SystemClock.uptimeMillis();
                chartTouch(chart, now, MotionEvent.ACTION_CANCEL, 2);
                chartTouch(chart, now, MotionEvent.ACTION_DOWN, 1);
            });
            SystemClock.sleep(ViewConfiguration.getLongPressTimeout() + 350);
            screen.onActivity(activity -> assertFalse(activity.findViewById(R.id.linechart).hasWindowFocus()));
        }
    }

    private static void chartTouch(View chart, long start, int action, int count) {
        var ids = new MotionEvent.PointerProperties[count];
        var points = new MotionEvent.PointerCoords[count];
        for (int i = 0; i < count; i++) {
            ids[i] = new MotionEvent.PointerProperties();
            ids[i].id = i;
            ids[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            points[i] = new MotionEvent.PointerCoords();
            points[i].x = chart.getWidth() * (0.4f + i * 0.2f);
            points[i].y = chart.getHeight() / 2f;
        }
        MotionEvent event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action,
                count, ids, points, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        chart.dispatchTouchEvent(event);
        event.recycle();
    }

    @Test
    public void manualEntryRejectsOversizedTimeAndSupportsQuickDismissal() {
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                var dialog = com.aricneto.twistytimer.fragment.dialog.AddTimeDialog.newInstance(
                        "333", "manual-entry-test", "");
                dialog.showNow(activity.getSupportFragmentManager(), "manual-entry");
                View view = dialog.requireView();
                EditText input = view.findViewById(R.id.edit_text_time);
                input.setText("99999999999999");
                view.findViewById(R.id.button_save).performClick();
                assertNotNull(input.getError());
                dialog.dismissNow();
            });
            waitUi();
        }
    }

    @Test
    public void multiBlindSwitchesBatchesAndNumbersEachCube() {
        var prefs = Prefs.getPrefs();
        String key = TwistyTimer.getAppContext().getString(R.string.pk_last_used_category) + "333";
        String previous = prefs.getString(key, null);
        String puzzle = Prefs.getString(R.string.pk_last_used_puzzle, null);
        Prefs.edit().putString(R.string.pk_last_used_puzzle, "333").apply();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            waitUi();
            for (int count : new int[]{1, 5, 10, 3, 1}) {
                String category = count == 1 ? "Normal" : "Multi-blind / " + count;
                prefs.edit().putString(key, category).apply();
                screen.onActivity(activity -> {
                    var parent = (com.aricneto.twistytimer.fragment.TimerFragmentMain)
                            find(activity.getSupportFragmentManager(), "TimerFragmentMain");
                    parent.onUpdateDialog("333");
                });
                long deadline = SystemClock.uptimeMillis() + 20000;
                String[] batch = {null};
                do {
                    waitUi();
                    screen.onActivity(activity -> {
                        var page = timer(activity);
                        if (page != null && category.equals(get(page, "currentPuzzleCategory")))
                            batch[0] = (String) get(page, "realScramble");
                    });
                } while (batch[0] == null && SystemClock.uptimeMillis() < deadline);
                assertNotNull(category, batch[0]);
                assertEquals(category, count, batch[0].split("\n").length);
                if (count == 1) continue;
                screen.onActivity(activity -> {
                    var root = timer(activity).requireView();
                    assertEquals(activity.getString(R.string.multi_open, count),
                            ((TextView) root.findViewById(R.id.scramble_text)).getText().toString());
                    assertTrue(root.findViewById(R.id.scramble_box).performClick());
                });
                waitUi();
                screen.onActivity(activity -> {
                    DialogFragment sheet = (DialogFragment) find(activity.getSupportFragmentManager(),
                            "BottomSheetDetailDialog");
                    LinearLayout rows = sheet.requireView().findViewById(R.id.multi_scrambles);
                    assertEquals(count, rows.getChildCount());
                    String[] scrambles = batch[0].split("\n");
                    for (int i = 0; i < count; i++) {
                        TextView number = rows.getChildAt(i).findViewById(R.id.cube_number);
                        TextView moves = rows.getChildAt(i).findViewById(R.id.cube_moves);
                        assertEquals(activity.getString(R.string.multi_cube_label, i + 1, count), number.getText());
                        assertEquals(scrambles[i].trim(), moves.getText().toString());
                    }
                    sheet.dismissNow();
                });
                waitUi();
            }
        } finally {
            prefs.edit().putString(key, previous).apply();
            Prefs.edit().putString(R.string.pk_last_used_puzzle, puzzle).apply();
        }
    }

    @Test
    public void unarchiveHandlesEmptyArchiveAndInvalidCounts() {
        org.junit.Assume.assumeTrue(Build.VERSION.SDK_INT >= 29);
        var db = TwistyTimer.getDBHandler();
        var connection = db.getReadableDatabase();
        String category = "unarchive-test-" + UUID.randomUUID();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                var list = com.aricneto.twistytimer.fragment.TimerListFragment.newInstance("333", category, false);
                activity.getSupportFragmentManager().beginTransaction()
                        .replace(R.id.main_activity_container, list).commitNow();
                call(list, "showUnarchiveDialog");
            });
            waitUi();
            screen.onActivity(activity -> {
                assertTrue(connection.isOpen());
                android.widget.Button ok = unarchiveButton();
                assertEquals(activity.getText(android.R.string.ok), ok.getText());
                ok.performClick();
            });
            waitUi();
            long id = db.addSolve(new Solve(12340, "333", category,
                    System.currentTimeMillis(), null, PuzzleUtils.NO_PENALTY, null, true));
            try {
                for (String amount : new String[]{"999999999999999999", "1"}) {
                    screen.onActivity(activity ->
                            call(find(activity.getSupportFragmentManager(), "TimerListFragment"), "showUnarchiveDialog"));
                    waitUi();
                    screen.onActivity(activity -> {
                        var button = unarchiveButton();
                        var input = dialogInput(button.getRootView());
                        assertNotNull(input);
                        assertEquals(android.text.InputType.TYPE_CLASS_NUMBER, input.getInputType());
                        input.setText(amount);
                        button.performClick();
                    });
                    waitUi();
                    assertEquals(!amount.equals("1"), db.getSolve(id).isHistory());
                }
                screen.onActivity(activity -> {
                    var fm = activity.getSupportFragmentManager();
                    var dialog = com.aricneto.twistytimer.fragment.dialog.TimeDialog.newInstance(id);
                    dialog.showNow(fm, "legacy-time");
                    assertEquals(View.GONE, dialog.requireView().findViewById(R.id.scrambleText).getVisibility());
                    dialog.dismissNow();
                });
            } finally {
                db.deleteSolveByID(id);
            }
        }
    }

    @androidx.annotation.RequiresApi(29)
    private static Button unarchiveButton() {
        for (View root : android.view.inspector.WindowInspector.getGlobalWindowViews()) {
            Button button = root.findViewById(android.R.id.button1);
            if (button != null && button.isShown()) return button;
        }
        throw new AssertionError("Unarchive dialog was not visible");
    }

    private static EditText dialogInput(View view) {
        if (view instanceof EditText input) return input;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText input = dialogInput(group.getChildAt(i));
                if (input != null) return input;
            }
        }
        return null;
    }

    @Test
    public void doubleTapShowsOnlyOnePicker() {
        try (var sc = ActivityScenario.launch(MainActivity.class)) {
            waitUi();
            sc.onActivity(
                    a -> {
                        View v = a.findViewById(R.id.puzzleSpinner);
                        v.performClick();
                        v.performClick();
                    });
            waitUi();
            sc.onActivity(
                    a ->
                            assertEquals(
                                    1L,
                                    a.getSupportFragmentManager().getFragments().stream()
                                            .filter(x -> x instanceof DialogFragment)
                                            .count()));
        }
    }

    @Test
    public void chartHandlesMissingAverageSeries() {
        try (var sc = ActivityScenario.launch(MainActivity.class)) {
            sc.onActivity(
                    a -> {
                        var stats =
                                ChartStatistics.newCurrentSessionChartStatistics(new ChartStyle(a));
                        var chart = new LineChart(a);
                        for (int i = 0; i < 200; i++) {
                            stats.applyTo(chart);
                            stats.addTime(16080 + i, 1700000000000L + i);
                        }
                        LineData data = (LineData) get(stats, "mChartData");
                        while (data.getDataSetCount() > 2) data.removeDataSet(2);
                        stats.applyTo(chart);
                        assertEquals(2, chart.getLegend().getEntries().size());
                    });
        }
    }

    @Test
    public void inspectionDnfAdvancesScramble() {
        Prefs.edit().putBoolean(R.string.pk_inspection_enabled, true).apply();
        try (var sc = ActivityScenario.launch(MainActivity.class)) {
            String[] original = new String[1];
            SystemClock.sleep(3600);
            sc.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        original[0] = (String) get(t, "realScramble");
                        assertNotNull(original[0]);
                        assertFalse(original[0].isEmpty());
                        ((View) get(t, "startTimerLayout"))
                                .dispatchTouchEvent(MotionEvent.obtain(0, 0, 0, 20, 20, 0));
                        ((View) get(t, "startTimerLayout"))
                                .dispatchTouchEvent(MotionEvent.obtain(0, 0, 1, 20, 20, 0));
                        assertTrue((boolean) get(t, "countingDown"));
                    });
            SystemClock.sleep(17800);
            sc.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        Solve solve = (Solve) get(t, "currentSolve");
                        assertEquals(
                                original[0],
                                TwistyTimer.getDBHandler().getSolve(solve.getId()).getScramble());
                    });
            SystemClock.sleep(2300);
            sc.onActivity(a -> assertNotEquals(original[0], get(timer(a), "realScramble")));
        }
    }

    @Test
    public void storedTimeMatchesDisplayAndReflectsEdits() {
        try (var sc = ActivityScenario.launch(MainActivity.class)) {
            waitUi();
            sc.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        call(t, "startChronometer");
                    });
            SystemClock.sleep(1080);
            sc.onActivity(
                    a -> {
                        Fragment t = timer(a);
                        call(t, "stopChronometer");
                        try {
                            Object clock = get(t, "chronometer");
                            Field start = clock.getClass().getDeclaredField("mStartedAt");
                            start.setAccessible(true);
                            start.setLong(clock, (long) get(clock, "mStoppedAt") - 16008);
                            call(clock, "updateText");
                        } catch (Exception ex) {
                            throw new RuntimeException(ex);
                        }
                        call(t, "addNewSolve");
                        Solve solve = (Solve) get(t, "currentSolve");
                        var db = TwistyTimer.getDBHandler();
                        assertEquals(
                                "16.00", ((TextView) get(t, "chronometer")).getText().toString());
                        assertEquals(16000, db.getSolve(solve.getId()).getTime());
                        assertEquals(
                                "16.08",
                                PuzzleUtils.convertTimeToString(16080, PuzzleUtils.FORMAT_DEFAULT));
                        assertEquals(
                                "16.00",
                                PuzzleUtils.convertTimeToString(16009, PuzzleUtils.FORMAT_DEFAULT));
                        assertEquals(
                                "16.01",
                                PuzzleUtils.convertTimeToString(16010, PuzzleUtils.FORMAT_DEFAULT));
                    });
            SystemClock.sleep(900);
            sc.onActivity(a -> ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(1, false));
            waitUi();
            sc.onActivity(
                    a -> {
                        var db = TwistyTimer.getDBHandler();
                        Solve solve = db.getSolve(((Solve) get(timer(a), "currentSolve")).getId());
                        db.updateSolve(
                                PuzzleUtils.applyPenalty(solve, PuzzleUtils.PENALTY_PLUSTWO));
                        changed();
                    });
            waitUi();
            sc.onActivity(
                    a -> {
                        assertTrue(
                                ((TextView) get(timer(a), "chronometer"))
                                        .getText()
                                        .toString()
                                        .startsWith("18.00"));
                        var db = TwistyTimer.getDBHandler();
                        Solve edited = db.getSolve(((Solve) get(timer(a), "currentSolve")).getId());
                        db.updateSolve(PuzzleUtils.applyPenalty(edited, PuzzleUtils.PENALTY_DNF));
                        changed();
                    });
            waitUi();
            sc.onActivity(
                    a -> {
                        assertEquals(
                                "DNF",
                                ((TextView) get(timer(a), "chronometer")).getText().toString());
                        Solve solve = (Solve) get(timer(a), "currentSolve");
                        solve = TwistyTimer.getDBHandler().getSolve(solve.getId());
                        TwistyTimer.getDBHandler().deleteSolve(solve);
                        com.aricneto.twistytimer.utils.TTIntent.broadcast(
                                com.aricneto.twistytimer.utils.TTIntent.CATEGORY_TIME_DATA_CHANGES,
                                com.aricneto.twistytimer.utils.TTIntent.ACTION_TIMES_MODIFIED);
                    });
            waitUi();
            sc.onActivity(a -> ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(0, false));
            waitUi();
            sc.onActivity(
                    a -> {
                        assertNull(get(timer(a), "currentSolve"));
                        assertEquals(
                                "0.00",
                                ((TextView) get(timer(a), "chronometer")).getText().toString());
                    });
        }
    }

    @Test
    public void tabSwitchAndBackClearSelection() {
        Prefs.edit().putBoolean(R.string.pk_inspection_enabled, false).apply();
        try (var sc = ActivityScenario.launch(MainActivity.class)) {
            SystemClock.sleep(3800);
            sc.onActivity(
                    a -> {
                        call(timer(a), "startChronometer");
                    });
            SystemClock.sleep(1140);
            sc.onActivity(
                    a -> {
                        call(timer(a), "stopChronometer");
                        call(timer(a), "addNewSolve");
                    });
            SystemClock.sleep(1300);
            sc.onActivity(
                    a -> {
                        ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(1, false);
                    });
            SystemClock.sleep(1800);
            sc.onActivity(
                    a -> {
                        RecyclerView list = a.findViewById(R.id.list);
                        assertTrue(list.getChildAt(0).findViewById(R.id.root).performLongClick());
                        assertFalse(((List<?>) get(list.getAdapter(), "selectedItems")).isEmpty());
                    });
            waitUi();
            sc.onActivity(a -> ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(0, false));
            waitUi();
            sc.onActivity(a -> ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(1, false));
            waitUi();
            sc.onActivity(
                    a -> {
                        var list = (RecyclerView) a.findViewById(R.id.list);
                        assertTrue(((List<?>) get(list.getAdapter(), "selectedItems")).isEmpty());
                    });
            waitUi();
            sc.onActivity(
                    a -> {
                        var list = (RecyclerView) a.findViewById(R.id.list);
                        assertTrue(list.getChildAt(0).findViewById(R.id.root).performLongClick());
                        assertFalse(((List<?>) get(list.getAdapter(), "selectedItems")).isEmpty());
                    });
            waitUi();
            InstrumentationRegistry.getInstrumentation()
                    .sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            waitUi();
            sc.onActivity(
                    a ->
                            assertTrue(
                                    ((List<?>)
                                                    get(
                                                            ((RecyclerView)
                                                                            a.findViewById(
                                                                                    R.id.list))
                                                                    .getAdapter(),
                                                            "selectedItems"))
                                            .isEmpty()));
        }
    }

    @Test
    public void backupRejectsUnknownIdsAndExplainsHistory() throws Exception {
        try (var sc = ActivityScenario.launch(MainActivity.class)) {
            String category = "Audit" + System.nanoTime();
            Object[] task = new Object[1];
            sc.onActivity(
                    a -> {
                        try {
                            File f = new File(a.getCacheDir(), "sample.txt");
                            try (PrintWriter w = new PrintWriter(f)) {
                                w.println("Puzzle,Category,Time,Date,Scramble,Penalty,Comment");
                                for (String id : new String[] {"333", "3x3"})
                                    w.println(
                                            "\""
                                                    + id
                                                    + "\";\""
                                                    + category
                                                    + "\";\"16080\";\""
                                                    + System.currentTimeMillis()
                                                    + "\";\"U R\";\"0\";\"\"");
                            }
                            Constructor<?> ctor =
                                    Class.forName(MainActivity.class.getName() + "$ImportSolves")
                                            .getDeclaredConstructors()[0];
                            ctor.setAccessible(true);
                            task[0] = ctor.newInstance(a, 2, Uri.fromFile(f), null, null);
                            ((AsyncTask) task[0]).execute(new Void[0]);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
            ((AsyncTask) task[0]).get();
            waitUi();
            var db = TwistyTimer.getDBHandler();
            try (var cur = db.getAllSolvesFrom("333", category)) {
                assertEquals(1, cur.getCount());
            }
            assertEquals(1, get(task[0], "successes"));
            assertEquals(1, get(task[0], "parseErrors"));
            assertEquals(0L, db.getNumArchivedSolves("3x3", category));
            assertEquals(1L, db.getNumArchivedSolves("333", category));
            TextView message =
                    ((android.app.Dialog) get(task[0], "mProgressDialog"))
                            .findViewById(android.R.id.message);
            assertTrue(
                    message.getText()
                            .toString()
                            .contains(
                                    message.getContext().getString(R.string.import_archive_hint)));
            assertEquals(1, db.unarchiveSolves("333", category, 1));
            assertEquals(0L, db.getNumArchivedSolves("333", category));
        }
    }
}
