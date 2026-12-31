package com.aricneto.twistytimer.activity;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.core.app.ActivityScenario;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.database.SolveGroups;
import com.aricneto.twistytimer.puzzle.TrainingOrientation;
import com.aricneto.twistytimer.stats.Distribution;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.AlgUtils;
import com.aricneto.twistytimer.utils.ScrambleGenerator;
import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PracticeTest {
    @Test public void orientations() {
        var prefs = Prefs.getPrefs();
        var initial = TrainingOrientation.read(prefs);
        try {
            var seen = new java.util.HashSet<String>();
            for (char up : TrainingOrientation.FACES.toCharArray()) {
                for (char front : TrainingOrientation.FACES.toCharArray()) {
                    if (front == up || front == TrainingOrientation.opposite(up)) continue;
                    var choice = new TrainingOrientation(up, front);
                    choice.save();
                    String state = TrainingOrientation.read(prefs).diagram("YRBWOGNX");
                    assertEquals(up, state.charAt(0));
                    assertEquals(front, state.charAt(2));
                    assertEquals(6, state.substring(0, 6).chars().distinct().count());
                    assertTrue(seen.add(state));
                    for (String subset : new String[]{"OLL", "PLL"}) {
                        for (String diagram : AlgUtils.getCaseColorStates(TwistyTimer.getAppContext(), subset)) {
                            assertEquals(up, choice.diagram(diagram).charAt(12));
                        }
                        assertNotNull(new ScrambleGenerator(subset).generateImageFromScramble(prefs, "R U R'"));
                    }
                }
            }
            assertEquals(24, seen.size());
            assertEquals("W R G".replace(" ", ""), new TrainingOrientation('W','G').diagram("YRB"));
        } finally {
            initial.save();
        }
    }

    @Test public void groups() {
        var db = TwistyTimer.getDBHandler().getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS sessions (id INTEGER PRIMARY KEY, name TEXT, "
                    + "type TEXT, category TEXT, UNIQUE(type, category, name))");
            db.execSQL("CREATE TABLE IF NOT EXISTS members (solve INTEGER PRIMARY KEY, stamp INTEGER, session INTEGER)");
            db.execSQL("INSERT INTO times(_id,type,subtype,time,date,penalty,history,comment,scramble) "
                    + "VALUES(-888,'333','test',12000,200,1,0,'sample','U')");
            SolveGroups.changeSession(db,"333","test","example",true);
            assertTrue(TwistyTimer.getDBHandler().getSolve(-888).isHistory());
            SolveGroups.changeSession(db,"333","test","example",false);
            assertFalse(TwistyTimer.getDBHandler().getSolve(-888).isHistory());
            db.execSQL("INSERT INTO times(_id,type,subtype,time,date,penalty,history,comment,scramble) "
                    + "VALUES(-889,'333','test',13000,210,0,0,'added after resume','R')");
            SolveGroups.changeSession(db, "333", "test", "example", false);
            assertFalse(TwistyTimer.getDBHandler().getSolve(-889).isHistory());
            SolveGroups.moveTo(java.util.Collections.singletonList(-888L),"222","destination");
            var solve = TwistyTimer.getDBHandler().getSolve(-888);
            assertEquals("222",solve.getPuzzle());
            assertEquals("destination",solve.getSubtype());
            assertEquals("sample",solve.getComment());
            assertEquals("U",solve.getScramble());
            assertEquals(1,solve.getPenalty());
        } finally {
            db.endTransaction();
        }
    }

    @Test public void practiceCases() {
        assertEquals(41, com.aricneto.twistytimer.puzzle.PracticeAlgorithms.cases("F2L").size());
        assertEquals(42, com.aricneto.twistytimer.puzzle.PracticeAlgorithms.cases("CMLL").size());
        for (String name : new String[]{"F2L", "CMLL", "2x2 OLL", "2x2 PBL"}) {
            for (String alg : com.aricneto.twistytimer.puzzle.PracticeAlgorithms.cases(name)) {
                String moves = com.aricneto.twistytimer.puzzle.PracticeAlgorithms.inverse(alg);
                var state = com.aricneto.twistytimer.solver.RubiksCubeSolver.State.id.applySequence(moves.split(" "));
                for (int i = 4; i < 8; i++) {
                    if (name.equals("F2L") && i == 6 || name.equals("2x2 PBL")) continue;
                    assertEquals(alg, i, state.cornersPermutation[i]);
                    assertEquals(alg, 0, state.cornersOrientation[i]);
                }
                if (name.equals("F2L") || name.equals("CMLL")) {
                    for (int i : new int[]{0,1,3,8,9,10,11}) {
                        assertEquals(alg, i, state.edgesPermutation[i]);
                        assertEquals(alg, 0, state.edgesOrientation[i]);
                    }
                }
            }
        }
    }

    @Test public void block() {
        String moves = "R2 U B L2 U F2 R B D L U2 B2 R D2";
        String hint = com.aricneto.twistytimer.solver.BlockHint.solve(moves);
        var state = com.aricneto.twistytimer.solver.RubiksCubeSolver.State.id
                .applySequence((moves + " " + hint).trim().split(" "));
        for (int i : new int[]{0,3,11}) {
            assertEquals(i, state.edgesPermutation[i]);
            assertEquals(0, state.edgesOrientation[i]);
        }
        for (int i : new int[]{4,7}) {
            assertEquals(i, state.cornersPermutation[i]);
            assertEquals(0, state.cornersOrientation[i]);
        }
    }

    @Test public void linksAndQueue() {
        String scramble = "U2 R D'";
        String url = com.aricneto.twistytimer.puzzle.ScrambleQueue.link("333",scramble);
        assertEquals(scramble, com.aricneto.twistytimer.puzzle.ScrambleQueue.validate(android.net.Uri.parse(url)));
        assertNull(com.aricneto.twistytimer.puzzle.ScrambleQueue.validate(android.net.Uri.parse(url + "illegal")));
        com.aricneto.twistytimer.puzzle.ScrambleQueue.replace("333","__testing",scramble + "\nF2");
        assertEquals(scramble,com.aricneto.twistytimer.puzzle.ScrambleQueue.take("333","__testing"));
        assertEquals("F2",com.aricneto.twistytimer.puzzle.ScrambleQueue.take("333","__testing"));
        assertNull(com.aricneto.twistytimer.puzzle.ScrambleQueue.take("333","__testing"));
    }

    @Test public void exchange() throws Exception {
        var data = new org.json.JSONObject();
        data.put("properties", new org.json.JSONObject().put("sessionData",
                new org.json.JSONObject().put("3", new org.json.JSONObject()
                        .put("name","test group").put("opt",new org.json.JSONObject().put("scrType","222so"))).toString()));
        data.put("session3", new org.json.JSONArray()
                .put(new org.json.JSONArray().put(new org.json.JSONArray().put(2000).put(12340))
                        .put("R U").put("hello").put(1511111111))
                .put(new org.json.JSONArray().put(new org.json.JSONArray().put(-1).put(45000))
                        .put("U2").put("").put(1511111112)));
        var db = TwistyTimer.getDBHandler().getWritableDatabase();
        db.beginTransaction();
        try {
            var solves = com.aricneto.twistytimer.database.PracticeExchange.csTimer(data);
            assertEquals(14340,solves.get(0).getTime());
            assertEquals(2,solves.get(1).getPenalty());
            assertEquals("222",solves.get(0).getPuzzle());
            assertEquals(2,com.aricneto.twistytimer.database.PracticeExchange.merge(solves));
            assertEquals(0,com.aricneto.twistytimer.database.PracticeExchange.merge(solves));
            var snapshot = com.aricneto.twistytimer.database.PracticeExchange.snapshot();
            var decoded = com.aricneto.twistytimer.database.PracticeExchange.decode(snapshot);
            assertTrue(decoded.stream().anyMatch(s -> s.getDate()==1511111111000L && s.getTime()==14340
                    && s.getComment().equals("hello") && s.getPenalty()==1 && s.getScramble().equals("R U")));
            assertEquals(0,com.aricneto.twistytimer.database.PracticeExchange.merge(decoded));
        } finally {
            db.endTransaction();
        }
    }

    @Test public void stackedPenalties() {
        var solve = new com.aricneto.twistytimer.items.Solve(12000,"333","Practice",1L,"",0,"",false);
        for (int index : new int[]{1, 5, 3, 9, 0}) {
            com.aricneto.twistytimer.utils.PuzzleUtils.applyPenalty(solve,index);
            assertEquals(12000 + (index == 0 ? 0 : index == 1 ? 2000 : 2000*(index-1)),solve.getTime());
        }
    }

    @Test public void practiceRun() {
        var prefs = Prefs.getPrefs();
        var before = prefs.getString("stages", null);
        try (var scenario = ActivityScenario.launch(MainActivity.class)) {
            prefs.edit().putString("stages","3").apply();
            scenario.onActivity(activity -> {
                var timer = (com.aricneto.twistytimer.layout.ChronometerMilli)
                        activity.findViewById(com.aricneto.twistify.R.id.chronometer);
                var run = new com.aricneto.twistytimer.utils.PracticeRun();
                timer.showRecordedTime(20000, 5);
                assertEquals(20000, timer.getElapsedTime());
                timer.setPenalty(com.aricneto.twistytimer.utils.PuzzleUtils.NO_PENALTY);
                assertEquals(12000, timer.getElapsedTime());
                timer.reset();
                timer.start();
                run.start();
                run.toggle(timer);
                long stopped = timer.getElapsedTime();
                android.os.SystemClock.sleep(100);
                assertEquals(stopped,timer.getElapsedTime());
                run.toggle(timer);
                assertTrue(run.onTap(timer));
                assertTrue(run.onTap(timer));
                assertFalse(run.onTap(timer));
                assertTrue(run.summary(5000).startsWith("Splits"));
                timer.stop();
                run.stop();
            });
        } finally {
            prefs.edit().putString("stages",before).apply();
        }
    }

    @Test public void pauseButtonControlsTimer() {
        var prefs = Prefs.getPrefs();
        boolean previous = prefs.getBoolean("practicePause", false);
        prefs.edit().putBoolean("practicePause", true).apply();
        try (var scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                var main = activity.getSupportFragmentManager().findFragmentByTag("fragment_main");
                main.getChildFragmentManager().executePendingTransactions();
                var timer = main.getChildFragmentManager().getFragments().stream()
                        .filter(com.aricneto.twistytimer.fragment.TimerFragment.class::isInstance)
                        .findFirst().orElseThrow();
                try {
                    var start = timer.getClass().getDeclaredMethod("startChronometer");
                    var stop = timer.getClass().getDeclaredMethod("stopChronometer");
                    var buttonField = timer.getClass().getDeclaredField("pauseButton");
                    start.setAccessible(true);
                    stop.setAccessible(true);
                    buttonField.setAccessible(true);
                    var button = (android.widget.Button) buttonField.get(timer);
                    var clock = (com.aricneto.twistytimer.layout.ChronometerMilli)
                            timer.requireView().findViewById(com.aricneto.twistify.R.id.chronometer);
                    start.invoke(timer);
                    try {
                        assertTrue(button.isShown());
                        assertTrue(button.performClick());
                        assertEquals(activity.getString(com.aricneto.twistify.R.string.practice_resume),
                                button.getText().toString());
                        long pausedTime = clock.getElapsedTime();
                        android.os.SystemClock.sleep(100);
                        assertEquals(pausedTime, clock.getElapsedTime());
                        assertTrue(button.performClick());
                        android.os.SystemClock.sleep(50);
                        assertTrue(clock.getElapsedTime() > pausedTime);
                    } finally {
                        stop.invoke(timer);
                    }
                    assertEquals(android.view.View.GONE, button.getVisibility());
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
            });
        } finally {
            prefs.edit().putBoolean("practicePause", previous).apply();
        }
    }

    @Test public void dailyChart() {
        var p = Prefs.getPrefs();
        boolean original = p.getBoolean("dailyChart",false);
        p.edit().putBoolean("dailyChart",true).apply();
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                var stats = com.aricneto.twistytimer.stats.ChartStatistics.newCurrentSessionChartStatistics(
                        new com.aricneto.twistytimer.stats.ChartStyle(activity));
                long start = new org.joda.time.LocalDate(2025, 1, 1).toDateTimeAtStartOfDay().getMillis();
                stats.addTime(10000,start);
                stats.addTime(20000,start + 5000);
                stats.addDNF(start + 10000);
                stats.addTime(11000,start + 3 * 86400000L);
                var chart = new com.github.mikephil.charting.charts.LineChart(activity);
                stats.applyTo(chart);
                var daily = chart.getData().getDataSetByIndex(0);
                assertEquals(2,daily.getEntryCount());
                assertEquals(15f,daily.getEntryForIndex(0).getY(),0.001f);
                assertEquals(3f,daily.getEntryForIndex(1).getX(),0.001f);
                assertFalse(chart.getAxisRight().getLimitLines().isEmpty());
            });
        } finally {
            p.edit().putBoolean("dailyChart",original).apply();
        }
    }

    @Test public void darkSettingsUseLightSystemBarIcons() {
        var prefs = Prefs.getPrefs();
        String previous = prefs.getString("appearanceMode", null);
        prefs.edit().putString("appearanceMode", "black").apply();
        try (var screen = ActivityScenario.launch(SettingsActivity.class)) {
            screen.onActivity(activity -> {
                assertFalse(androidx.core.view.WindowCompat.getInsetsController(
                        activity.getWindow(), activity.getWindow().getDecorView()).isAppearanceLightStatusBars());
                var settings = (SettingsActivity.SettingsFragment) activity.getSupportFragmentManager()
                        .findFragmentByTag("fragment_settings");
                assertNotNull(settings.findPreference("appearanceMode"));
            });
        } finally {
            prefs.edit().putString("appearanceMode", previous).apply();
        }
    }

    @Test public void settings() {
        try (var screen = ActivityScenario.launch(SettingsActivity.class)) {
            screen.onActivity(activity -> {
                var fragment = (SettingsActivity.SettingsFragment) activity.getSupportFragmentManager()
                        .getFragments().get(0);
                for (String key : new String[]{"practiceColors","practiceBackup","practiceImport","stages",
                        "tempo","largeActions","practicePause","continuousEntry","appearanceMode"})
                    assertNotNull(key,fragment.findPreference(key));
                fragment.findPreference("practiceBackup").performClick();
            });
        }
    }

    @Test public void restorePractice() throws Exception {
        var prefs = Prefs.getPrefs();
        var hold = TrainingOrientation.read(prefs);
        var before = prefs.getString("algs.My algorithms", null);
        var db = TwistyTimer.getDBHandler().getWritableDatabase();
        db.beginTransaction();
        try {
            new TrainingOrientation('W','G').save();
            prefs.edit().putString("algs.My algorithms","U F L").apply();
            var copy = com.aricneto.twistytimer.database.PracticeExchange.snapshot();
            assertTrue(copy.getJSONArray("algorithms").length() > 0);
            new TrainingOrientation('Y','R').save();
            prefs.edit().putString("algs.My algorithms","F2").apply();
            com.aricneto.twistytimer.database.PracticeExchange.restore(copy,false);
            assertEquals('Y',TrainingOrientation.read(prefs).top);
            com.aricneto.twistytimer.database.PracticeExchange.restore(copy,true);
            assertEquals('W',TrainingOrientation.read(prefs).top);
            assertEquals("U F L",prefs.getString("algs.My algorithms",null));
        } finally {
            db.endTransaction();
            hold.save();
            prefs.edit().putString("algs.My algorithms",before).apply();
        }
    }

    @Test public void eventSettings() {
        assertTrue(com.aricneto.twistytimer.puzzle.PracticeEvents.blindfolded("333bf"));
        assertTrue(com.aricneto.twistytimer.puzzle.PracticeEvents.blindfolded("444bf"));
        assertTrue(com.aricneto.twistytimer.puzzle.PracticeEvents.blindfolded("555bf"));
        assertFalse(com.aricneto.twistytimer.puzzle.PracticeEvents.blindfolded("333oh"));
        assertTrue(com.aricneto.twistytimer.puzzle.PracticeEvents.blindfolded("333mbf"));
        assertEquals(10,com.aricneto.twistytimer.puzzle.PracticeEvents.count("333mbf", "Multi-blind / 10"));
        assertEquals(1,com.aricneto.twistytimer.puzzle.PracticeEvents.count("333mbf", "Multi-blind / 99999"));
        assertEquals(1,com.aricneto.twistytimer.puzzle.PracticeEvents.count("333mbf", "Normal"));
        assertTrue(com.aricneto.twistytimer.puzzle.PracticeEvents.isManual("custom"));
        for (String name : new String[]{"2x2 OLL", "2x2 PBL"}) {
            for (String solution : com.aricneto.twistytimer.puzzle.PracticeAlgorithms.cases(name)) {
                assertNotNull(new ScrambleGenerator("222").generateImageFromScramble(Prefs.getPrefs(),
                        com.aricneto.twistytimer.puzzle.PracticeAlgorithms.inverse(solution)));
            }
        }
    }

    @Test public void legacyPracticeMovesWithNamedSessions() throws Exception {
        var handler = TwistyTimer.getDBHandler();
        try (var db = android.database.sqlite.SQLiteDatabase.create(null)) {
            handler.onCreate(db);
            db.execSQL("INSERT INTO times VALUES "
                    + "(1,'333','Normal',15000,10,'U F',0,'regular',0),"
                    + "(2,'333','3x3 blindfolded',25000,11,'U2 F2',0,'blindfolded',1),"
                    + "(3,'333','Multi-blind / 3',35000,12,'R U',0,'multi',0),"
                    + "(4,'222','Practice / 2x2 OLL',5000,13,'R2 U2',0,'case',0),"
                    + "(5,'333','Custom / Mirror',5000,14,'L2 U2',0,'custom',1),"
                    + "(6,'444','4x4 blindfolded',5000,15,'L2 U2',0,'blind',1),"
                    + "(7,'555','5x5 blindfolded',5000,16,'L2 U2',0,'blind',1)");
            com.aricneto.twistytimer.database.SolveGroups.changeSession(db, "333", "Multi-blind / 3", "Batch", true);
            com.aricneto.twistytimer.database.SolveGroups.changeSession(db, "333", "Multi-blind / 3", "Batch", false);
            handler.onUpgrade(db, 10, 11);
            try (var rows = db.rawQuery("SELECT type, comment, history FROM times ORDER BY _id", null)) {
                for (String type : new String[]{"333", "333bf", "333mbf", "alg-practice", "custom", "444bf", "555bf"}) {
                    assertTrue(rows.moveToNext());
                    assertEquals(type, rows.getString(0));
                    if (type.equals("333mbf")) {
                        assertEquals("multi", rows.getString(1));
                        assertEquals(0, rows.getInt(2));
                    }
                }
                assertFalse(rows.moveToNext());
            }
            assertEquals(1, android.database.DatabaseUtils.queryNumEntries(db, "sessions",
                    "type='333mbf' AND name='Batch' AND category='Multi-blind / 3'"));
            assertEquals(1, android.database.DatabaseUtils.queryNumEntries(db, "active_sessions",
                    "type='333mbf' AND category='Multi-blind / 3'"));
            assertEquals(1, android.database.DatabaseUtils.queryNumEntries(db, "members", "solve=3 AND stamp=12"));
        }
        var snapshot = new org.json.JSONObject("{\"version\":1,\"times\":[[\"333\",\"Custom / Mirror\",5000,11,\"R U\",0,\"\",0]]}");
        assertEquals("custom", com.aricneto.twistytimer.database.PracticeExchange.decode(snapshot).get(0).getPuzzle());
    }

    @Test public void switchToFto() {
        String last = Prefs.getString(com.aricneto.twistify.R.string.pk_last_used_puzzle, "333");
        try (var screen = ActivityScenario.launch(MainActivity.class)) {
            android.os.SystemClock.sleep(3500);
            var text = new java.util.concurrent.atomic.AtomicReference<String>();
            var bitmap = new java.util.concurrent.atomic.AtomicReference<android.graphics.drawable.Drawable>();
            screen.onActivity(activity -> {
                var parent = (com.aricneto.twistytimer.fragment.TimerFragmentMain)
                        activity.getSupportFragmentManager().findFragmentByTag("fragment_main");
                parent.onUpdateDialog("333");
            });
            android.os.SystemClock.sleep(1500);
            long started = android.os.SystemClock.elapsedRealtime();
            screen.onActivity(activity -> {
                var parent = (com.aricneto.twistytimer.fragment.TimerFragmentMain)
                        activity.getSupportFragmentManager().findFragmentByTag("fragment_main");
                parent.onUpdateDialog("fto");
            });
            long visible = 0;
            for (int i = 0; i < 200; i++) {
                android.os.SystemClock.sleep(50);
                screen.onActivity(activity -> {
                    var main = activity.getSupportFragmentManager().findFragmentByTag("fragment_main");
                    for (var child : main.getChildFragmentManager().getFragments()) {
                        if (!(child instanceof com.aricneto.twistytimer.fragment.TimerFragment) || child.getView()==null)
                            continue;
                        try {
                            var field = child.getClass().getDeclaredField("realScramble");
                            field.setAccessible(true);
                            String moves = (String) field.get(child);
                            if (moves == null || moves.isEmpty() || !moves.contains(" ")) return;
                            text.set(moves);
                            android.widget.ImageView image = child.requireView().findViewById(
                                    com.aricneto.twistify.R.id.scramble_img);
                            bitmap.set(image.getDrawable());
                        } catch (ReflectiveOperationException error) {
                            throw new AssertionError(error);
                        }
                    }
                });
                if (text.get() != null && visible == 0) visible = android.os.SystemClock.elapsedRealtime() - started;
                if (visible > 0 && bitmap.get()!=null) break;
            }
            android.util.Log.i("PracticeFto","switch=" + visible + " includingDiagram="
                    + (android.os.SystemClock.elapsedRealtime()-started));
            assertNotNull(text.get());
            assertNotNull(bitmap.get());
            assertNotNull(new ScrambleGenerator("fto").generateImageFromScramble(Prefs.getPrefs(),text.get()));
            assertTrue("Slow warm FTO switch: " + visible, visible > 0 && visible < 3000);
        } finally {
            Prefs.edit().putString(com.aricneto.twistify.R.string.pk_last_used_puzzle,last).apply();
        }
    }

    @Test public void fto() throws Exception {
        long start = android.os.SystemClock.elapsedRealtime();
        String first = com.aricneto.twistytimer.puzzle.FtoScrambles.next();
        long once = android.os.SystemClock.elapsedRealtime();
        String second = com.aricneto.twistytimer.puzzle.FtoScrambles.next();
        long twice = android.os.SystemClock.elapsedRealtime();
        android.util.Log.i("PracticeFto", "first=" + (once - start) + " second=" + (twice - once));
        assertNotEquals(first,second);
        var generator = new ScrambleGenerator("fto");
        for (String scramble : new String[]{first,second})
            assertNotNull(generator.generateImageFromScramble(Prefs.getPrefs(),scramble));
    }

    @Test public void statistics() {
        Distribution d = new Distribution();
        for (int value : new int[]{15000, 10000, 20000, 100000, 30000}) d.add(value);
        assertEquals(20000, d.median());
        assertEquals(21666, d.trimmed(5));
    }

    @Test public void picker() {
        try (var scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                var sheet = com.aricneto.twistytimer.fragment.dialog.BottomSheetTrainerDialog.newInstance(
                        com.aricneto.twistytimer.puzzle.TrainerScrambler.TrainerSubset.OLL, "Normal");
                sheet.showNow(activity.getSupportFragmentManager(), "test_training");
                android.widget.LinearLayout row = sheet.requireView().findViewById(
                        com.aricneto.twistify.R.id.training_orientation);
                assertEquals(3,row.getChildCount());
                assertTrue(row.getChildAt(0).performClick());
            });
        }
    }
}
