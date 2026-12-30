package com.aricneto.twistytimer.database;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;
import static android.provider.DocumentsContract.Document.*;

public final class PracticeExchange {
    private PracticeExchange() {}

    public static List<Solve> csTimer(JSONObject data) throws JSONException {
        var solves = new ArrayList<Solve>();
        JSONObject settings = data.optJSONObject("properties");
        String meta = settings == null ? "" : settings.optString("sessionData");
        JSONObject sessions = meta.isEmpty() ? new JSONObject() : new JSONObject(meta);
        for (var keys = data.keys(); keys.hasNext();) {
            String key = keys.next();
            if (!key.matches("session[0-9]+")) continue;
            String id = key.substring(7);
            JSONObject session = sessions.optJSONObject(id);
            String name = session == null ? key : session.optString("name", key);
            JSONObject options = session == null ? null : session.optJSONObject("opt");
            String event = options == null ? "333" : options.optString("scrType","333");
            String type = puzzle(event);
            if (type == null) {
                type = PuzzleUtils.TYPE_333;
                name = "Custom / " + event + " / " + name;
            }
            JSONArray entries = data.getJSONArray(key);
            for (int i = 0; i < entries.length(); i++) {
                JSONArray entry = entries.getJSONArray(i);
                JSONArray timing = entry.getJSONArray(0);
                int adjustment = timing.getInt(0);
                int penalty = adjustment == -1 ? PuzzleUtils.PENALTY_DNF
                        : adjustment == 2000 ? PuzzleUtils.PENALTY_PLUSTWO : PuzzleUtils.NO_PENALTY;
                if (adjustment != -1 && adjustment != 2000 && adjustment != 0)
                    throw new JSONException("Invalid penalty");
                int time = Math.addExact(timing.getInt(1), Math.max(0, adjustment));
                if (time < 0) throw new JSONException("Invalid time");
                String comment = entry.optString(2, "");
                if (timing.length() > 2) comment += "\nStage timestamps (ms): " + timing.toString();
                solves.add(new Solve(time, type, name, Math.multiplyExact(entry.getLong(3), 1000L),
                        entry.optString(1, ""), penalty, comment, true));
            }
        }
        if (solves.isEmpty()) throw new JSONException("No csTimer solves");
        return solves;
    }

    private static String puzzle(String event) {
        switch (event) {
            case "222so": case "222o": return PuzzleUtils.TYPE_222;
            case "444wca": return PuzzleUtils.TYPE_444;
            case "555wca": return PuzzleUtils.TYPE_555;
            case "666wca": return PuzzleUtils.TYPE_666;
            case "777wca": return PuzzleUtils.TYPE_777;
            case "pyrso": return PuzzleUtils.TYPE_PYRA;
            case "skbso": return PuzzleUtils.TYPE_SKEWB;
            case "clkwca": return PuzzleUtils.TYPE_CLOCK;
            case "mgmp": return PuzzleUtils.TYPE_MEGA;
            case "sqrs": return PuzzleUtils.TYPE_SQUARE1;
            case "333oh": case "333ni": return PuzzleUtils.TYPE_333;
            default: return PuzzleUtils.isSupportedPuzzle(event) ? event : null;
        }
    }

    public static int merge(List<Solve> solves) {
        var handler = TwistyTimer.getDBHandler();
        var db = handler.getWritableDatabase();
        db.beginTransaction();
        int inserted = 0;
        try {
            db.execSQL("CREATE INDEX IF NOT EXISTS practice_date ON times(date)");
            for (Solve solve : solves) {
                // A time edit, penalty change or category move must not resurrect the old
                // copy from a remote snapshot. Use the immutable timestamp and scramble.
                try (var same = db.rawQuery("SELECT 1 FROM times WHERE date=? AND scramble=? AND penalty!=? LIMIT 1",
                        new String[]{String.valueOf(solve.getDate()), solve.getScramble(),
                                String.valueOf(PuzzleUtils.PENALTY_HIDETIME)})) {
                    if (same.moveToFirst() && !solve.getScramble().isEmpty()) continue;
                }
                if (!handler.solveExists(solve)) {
                    if (handler.addSolve(solve) < 0) throw new android.database.SQLException();
                    inserted++;
                }
            }
            db.setTransactionSuccessful();
            return inserted;
        } finally {
            db.endTransaction();
        }
    }

    public static JSONObject read(Context context, Uri uri) throws Exception {
        try (var input = context.getContentResolver().openInputStream(uri);
             var reader = new BufferedReader(new InputStreamReader(java.util.Objects.requireNonNull(input), "UTF-8"))) {
            StringBuilder data = new StringBuilder();
            char[] buffer = new char[8192];
            int count;
            while ((count = reader.read(buffer)) != -1) {
                if (data.length() + count > 64000000) throw new IOException("File too large");
                data.append(buffer, 0, count);
            }
            return new JSONObject(data.toString());
        }
    }

    public static List<Solve> decode(JSONObject data) throws JSONException {
        if (data.getInt("version") != 1) throw new JSONException("Unsupported backup");
        JSONArray records = data.getJSONArray("times");
        List<Solve> result = new ArrayList<>();
        for (int i = 0; i < records.length(); i++) {
            JSONArray row = records.getJSONArray(i);
            String type = row.getString(0);
            int penalty = row.getInt(5);
            if (!(PuzzleUtils.isSupportedPuzzle(type) || type.equals("OLL") || type.equals("PLL"))
                    || row.getInt(2) < 0 || penalty < 0 || penalty >= PuzzleUtils.PENALTY_HIDETIME)
                throw new JSONException("Invalid solve");
            result.add(new Solve(row.getInt(2), type, row.getString(1), row.getLong(3), row.optString(4, ""),
                    penalty, row.optString(6, ""), true));
        }
        return result;
    }

    public static JSONObject snapshot() throws JSONException {
        var handler = TwistyTimer.getDBHandler();
        JSONArray times = new JSONArray();
        try (var c = handler.getAllSolves()) {
            while (c.moveToNext()) {
                times.put(new JSONArray().put(c.getString(1)).put(c.getString(2)).put(c.getInt(3))
                        .put(c.getLong(4)).put(c.isNull(5) ? "" : c.getString(5)).put(c.getInt(6))
                        .put(c.isNull(7) ? "" : c.getString(7)).put(c.getInt(8)));
            }
        }
        JSONArray algorithms = new JSONArray();
        try (var c = handler.getAlgorithmSettings()) {
            while (c.moveToNext()) algorithms.put(new JSONArray().put(c.getString(0)).put(c.getString(1))
                    .put(c.getString(2)).put(c.getInt(3)));
        }
        JSONObject custom = new JSONObject();
        for (var setting : Prefs.getPrefs().getAll().entrySet()) {
            String key = setting.getKey();
            if (key.startsWith("algs.") || key.startsWith("TRAINER_V2") || key.equals("training.orientation")) {
                Object value = setting.getValue();
                custom.put(key, value instanceof java.util.Set<?> set ? new JSONArray(set) : value);
            }
        }
        return new JSONObject().put("version", 1).put("times", times)
                .put("algorithms", algorithms).put("practice", custom);
    }

    public static int restore(JSONObject data, boolean restoreAlgorithms) throws Exception {
        var handler = TwistyTimer.getDBHandler();
        var db = handler.getWritableDatabase();
        List<Solve> solves = decode(data);
        var settings = Prefs.getPrefs().edit();
        int count;
        db.beginTransaction();
        try {
            if (restoreAlgorithms) {
                JSONArray algorithms = data.getJSONArray("algorithms");
                for (int index = 0; index < algorithms.length(); index++) {
                    JSONArray row = algorithms.getJSONArray(index);
                    int progress = row.getInt(3);
                    if (progress < 0 || progress > 100) throw new JSONException("Invalid progress");
                    handler.restoreAlgorithmSettings(row.getString(0), row.getString(1), row.getString(2), progress);
                }
                JSONObject practice = data.optJSONObject("practice");
                if (practice != null) {
                    for (var it = practice.keys(); it.hasNext();) {
                        String key = it.next();
                        if (key.startsWith("TRAINER_V2")) {
                            var selected = new java.util.HashSet<String>();
                            var values = practice.getJSONArray(key);
                            for (int i = 0; i < values.length(); i++) selected.add(values.getString(i));
                            settings.putStringSet(key,selected);
                        } else if (key.startsWith("algs.")) {
                            String text = practice.getString(key);
                            if (!text.matches("[LRUDFB2' \\n]+")) throw new JSONException("Invalid algorithm");
                            settings.putString(key,text);
                        } else if ("training.orientation".equals(key)) {
                            String value = practice.getString(key);
                            if (value.length() != 2) throw new JSONException("Invalid hold");
                            new com.aricneto.twistytimer.puzzle.TrainingOrientation(value.charAt(0), value.charAt(1));
                            settings.putString(key,value);
                        }
                    }
                }
            }
            count = merge(solves);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        if (restoreAlgorithms) settings.apply();
        return count;
    }

    public static synchronized int sync(Context context) throws Exception {
        var prefs = Prefs.getPrefs();
        String path = prefs.getString("practiceFolder", null);
        if (path == null) throw new IOException("Choose a folder first");
        Uri tree = Uri.parse(path);
        var resolver = context.getContentResolver();
        String root = DocumentsContract.getTreeDocumentId(tree);
        String device = prefs.getString("practiceDevice", null);
        if (device == null) {
            device = java.util.UUID.randomUUID().toString();
            prefs.edit().putString("practiceDevice", device).commit();
        }
        String prefix = "ticky-" + device + "-";
        var latest = new java.util.HashMap<String,String>();
        var files = new java.util.HashMap<String,Uri>();
        try (var cursor = resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, root),
                new String[]{COLUMN_DISPLAY_NAME, COLUMN_DOCUMENT_ID}, null, null, null)) {
            if (cursor == null) throw new IOException("Cannot list folder");
            while (cursor.moveToNext()) {
                String file = cursor.getString(0);
                if (file == null || !file.matches("ticky-[a-f0-9-]{36}-[0-9]{13}\\.json")) continue;
                files.put(file, DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(1)));
                String origin = file.substring(0, prefix.length());
                if (!latest.containsKey(origin) || latest.get(origin).compareTo(file) < 0) latest.put(origin, file);
            }
        }
        int added = 0;
        for (String file : latest.values()) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (!file.startsWith(prefix) && !prefs.getBoolean("merged." + file, false)) {
                added += merge(decode(read(context, files.get(file))));
                prefs.edit().putBoolean("merged." + file, true).apply();
            }
        }
        if (Thread.currentThread().isInterrupted() || !path.equals(prefs.getString("practiceFolder", null)))
            throw new InterruptedException();
        JSONObject data = snapshot();
        String json = data.toString();
        if (json.length() > 64000000) throw new IOException("Snapshot too large");
        Uri uri = DocumentsContract.createDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, root),
                "application/json", prefix + System.currentTimeMillis() + ".json");
        if (uri == null) throw new IOException("Unable to create backup");
        try {
            try (var writer = new OutputStreamWriter(java.util.Objects.requireNonNull(resolver.openOutputStream(uri)), "UTF-8")) {
                writer.write(json);
            }
            if (!json.equals(read(context, uri).toString())) throw new IOException("Incomplete backup");
        } catch (Exception failure) {
            try { DocumentsContract.deleteDocument(resolver, uri); } catch (Exception ignored) {}
            throw failure;
        }
        prefs.edit().putLong("lastPracticeSync", System.currentTimeMillis()).apply();
        return added;
    }
}
