package com.aricneto.twistytimer.activity;

import static org.junit.Assert.*;

import android.os.SystemClock;
import android.widget.EditText;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.viewpager.widget.ViewPager;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.database.PracticeExchange;
import com.aricneto.twistytimer.utils.Prefs;
import com.github.mikephil.charting.charts.LineChart;
import org.junit.Test;

/** Opt-in fixture. Run only against a disposable, seeded emulator. */
public class HistoryLoadTest {
    private static void report(String label, long start) {
        android.util.Log.i("HistoryLoad", label + " ms=" + (SystemClock.elapsedRealtime() - start));
    }

    @Test public void largeHistory() throws Exception {
        org.junit.Assume.assumeTrue("true".equals(androidx.test.platform.app.InstrumentationRegistry
                .getArguments().getString("seedHistory")));
        var db = TwistyTimer.getDBHandler().getWritableDatabase();
        // Seed only an explicitly opted-in, empty test installation.
        if (android.database.DatabaseUtils.queryNumEntries(db, "times") == 0) {
            db.execSQL("WITH RECURSIVE rows(i) AS (SELECT 0 UNION ALL SELECT i+1 FROM rows WHERE i<49999) "
                    + "INSERT INTO times(type,subtype,time,date,scramble,penalty,comment,history) "
                    + "SELECT '333',CASE WHEN i<48000 THEN 'Normal' ELSE 'Practice' END,"
                    + "10000+(i*7919%3500)*10,1680000000000+i*600000,"
                    + "'R U R'' U'' F2 L2 U2 B D R2 B F2 U D2 R L2 U2 R2',"
                    + "CASE WHEN i%137=0 THEN 2 ELSE 0 END,"
                    + "CASE WHEN i%1000=0 THEN 'needle' ELSE 'session' END,i>=45000 FROM rows");
        }
        assertTrue(android.database.DatabaseUtils.queryNumEntries(
                db, "times", "comment IN ('needle','session') AND date BETWEEN 1680000000000 AND 1710000000000", null) == 50000);
        Prefs.edit().putString(R.string.pk_last_used_puzzle, "333").apply();
        Prefs.getPrefs().edit().putString(TwistyTimer.getAppContext().getString(
                R.string.pk_last_used_category) + "333", "Normal").apply();
        verifyBackupWhileTiming();
        long launch = SystemClock.elapsedRealtime();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            report("launch", launch);
            SystemClock.sleep(2000);
            long start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> {
                ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(1, false);
            });
            await(screen, 45000);
            report("session", start);
            start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> {
                a.findViewById(R.id.nav_button_history).performClick();
            });
            await(screen, 3000);
            report("history", start);
            screen.onActivity(a -> a.findViewById(R.id.nav_button_history).performClick());
            await(screen, 45000);
            start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> ((RecyclerView) a.findViewById(R.id.list)).scrollToPosition(44990));
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            report("jump", start);
            start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.list);
                list.scrollBy(0, 400);
                assertTrue(list.getChildCount() > 0);
            });
            report("scroll", start);
            start = SystemClock.elapsedRealtime();
            var loader = new java.util.concurrent.atomic.AtomicReference<
                    com.aricneto.twistytimer.database.TimeTaskLoader>();
            screen.onActivity(a -> loader.set(new com.aricneto.twistytimer.database.TimeTaskLoader(
                    "333", "Normal", false, "", "time", "ASC")));
            try (var records = loader.get().loadInBackground()) {
                assertEquals(45000, records.getCount());
                assertTrue(records.moveToFirst());
                assertEquals(10000, records.getInt(3));
                report("sort by time", start);
                int previous = 0;
                do {
                    int time = records.getInt(3);
                    assertTrue(time >= previous);
                    previous = time;
                } while (records.moveToNext());
            }
            start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> ((EditText) a.findViewById(R.id.search_box)).setText("needle"));
            await(screen, 45);
            report("search", start);
            assertEquals(45, android.database.DatabaseUtils.queryNumEntries(
                    db, "times", "comment='needle' AND subtype='Normal' AND history=0", null));
            screen.onActivity(a -> ((EditText) a.findViewById(R.id.search_box)).setText(""));
            await(screen, 45000);
            start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(2, false));
            int[] count = {0};
            do {
                SystemClock.sleep(50);
                screen.onActivity(a -> {
                    LineChart chart = a.findViewById(R.id.linechart);
                    if (chart.getData() != null) count[0] = chart.getData().getEntryCount();
                });
            } while (count[0] < 45000 && SystemClock.elapsedRealtime() - start < 60000);
            report("graph entries=" + count[0], start);
            assertTrue(count[0] >= 45000);
            screen.onActivity(a -> {
                LineChart chart = a.findViewById(R.id.linechart);
                assertTrue(chart.getData().getDataSetByIndex(0).getEntryCount() > 40000);
                chart.zoom(40, 1, chart.getWidth() / 2f, chart.getHeight() / 2f);
            });
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(a -> ((LineChart) a.findViewById(R.id.linechart)).fitScreen());
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            start = SystemClock.elapsedRealtime();
            screen.onActivity(a -> a.findViewById(R.id.nav_button_history).performClick());
            screen.onActivity(a -> ((ViewPager) a.findViewById(R.id.pager)).setCurrentItem(1, false));
            await(screen, 3000);
            report("session switch", start);
        }
        long start = SystemClock.elapsedRealtime();
        var data = PracticeExchange.snapshot();
        var json = data.toString();
        assertEquals(2, android.database.DatabaseUtils.queryNumEntries(
                db, "times", "penalty=2 AND _id IN (1,138)", null));
        report("backup chars=" + json.length(), start);
        assertEquals(50000, data.getJSONArray("times").length());
        db.beginTransaction();
        try {
            db.execSQL("DELETE FROM times");
            db.execSQL("UPDATE algs SET algs='R U', progress=87 WHERE _id IN "
                    + "(SELECT MIN(_id) FROM algs GROUP BY subset)");
            start = SystemClock.elapsedRealtime();
            assertEquals(50000, PracticeExchange.restore(new org.json.JSONObject(json), true));
            report("restore", start);
            assertTrue(data.getJSONArray("algorithms").length() > 0);
            assertEquals(data.getJSONArray("algorithms").toString(), PracticeExchange.snapshot().getJSONArray("algorithms").toString());
            assertEquals(data.getJSONArray("times").toString(), PracticeExchange.snapshot().getJSONArray("times").toString());
        } finally {
            db.endTransaction();
        }
    }

    private static void verifyBackupWhileTiming() throws Exception {
        if (android.os.Build.VERSION.SDK_INT < 29) return;
        var app = TwistyTimer.getAppContext();
        var folder = new java.io.File(app.getCacheDir(), java.util.UUID.randomUUID().toString());
        assertTrue(folder.mkdir());
        var provider = new FolderExchangeTest.Folder(folder);
        var info = new android.content.pm.ProviderInfo();
        info.authority = FolderExchangeTest.TREE.getAuthority();
        provider.attachInfo(app, info);
        var resolver = android.content.ContentResolver.wrap(provider);
        var context = new android.content.ContextWrapper(app) {
            @Override public android.content.ContentResolver getContentResolver() { return resolver; }
        };
        var prefs = Prefs.getPrefs();
        var old = prefs.getAll();
        var worker = java.util.concurrent.Executors.newSingleThreadExecutor();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            UpstreamRegressionTest.waitUi();
            // Exclude initial chart/statistics loading and cold scramble generation.
            SystemClock.sleep(4000);
            prefs.edit().putString("practiceFolder", FolderExchangeTest.TREE.toString())
                    .putString("practiceDevice", java.util.UUID.randomUUID().toString()).commit();
            screen.onActivity(a -> UpstreamRegressionTest.call(UpstreamRegressionTest.timer(a), "startChronometer"));
            long start = SystemClock.elapsedRealtime();
            var backup = worker.submit(() -> PracticeExchange.sync(context));
            long maxWait = 0;
            int checks = 0;
            long[] reading = {0};
            do {
                SystemClock.sleep(50);
                long sent = SystemClock.elapsedRealtime();
                screen.onActivity(a -> {
                    var timer = UpstreamRegressionTest.timer(a);
                    var clock = (com.aricneto.twistytimer.layout.ChronometerMilli)
                            UpstreamRegressionTest.get(timer, "chronometer");
                    assertTrue(clock.getElapsedTime() >= reading[0]);
                    reading[0] = clock.getElapsedTime();
                });
                maxWait = Math.max(maxWait, SystemClock.elapsedRealtime() - sent);
                checks++;
            } while (!backup.isDone() && SystemClock.elapsedRealtime() - start < 120000);
            screen.onActivity(a -> UpstreamRegressionTest.call(UpstreamRegressionTest.timer(a), "stopChronometer"));
            assertEquals(0, (int) backup.get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(1, folder.list().length);
            report("folder backup timer samples=" + checks + " max UI wait=" + maxWait, start);
        } finally {
            worker.shutdownNow();
            var reset = prefs.edit();
            for (String key : new String[]{"practiceFolder", "practiceDevice", "lastPracticeSync"}) {
                if (old.get(key) instanceof String value) reset.putString(key, value);
                else if (old.get(key) instanceof Long value) reset.putLong(key, value);
                else reset.remove(key);
            }
            reset.commit();
            for (var file : folder.listFiles()) file.delete();
            folder.delete();
        }
    }

    private static void await(ActivityScenario<MainActivity> screen, int expected) {
        int[] rows = {-1};
        long start = SystemClock.elapsedRealtime();
        do {
            SystemClock.sleep(50);
            screen.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.list);
                if (list.getAdapter() != null) rows[0] = list.getAdapter().getItemCount();
            });
        } while (rows[0] != expected && SystemClock.elapsedRealtime() - start < 30000);
        assertEquals(expected, rows[0]);
    }
}
