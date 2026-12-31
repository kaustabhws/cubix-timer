package com.aricneto.twistytimer.database;

import com.aricneto.twistytimer.utils.PracticeMenu;
import com.aricneto.twistytimer.puzzle.PracticeEvents;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.aricneto.twistytimer.utils.TimerDialog;
import java.util.ArrayList;
import java.util.List;

public final class SolveGroups {
    private SolveGroups() {}

    public static void move(Context context, List<Long> ids, String current, Runnable changed) {
        if (ids.isEmpty()) return;
        List<String> types = new ArrayList<>();
        List<String> names = new ArrayList<>();
        boolean moves = PuzzleUtils.TYPE_333_FMC.equals(current);
        for (String type : PuzzleUtils.PUZZLE_TYPES) {
            if (moves != PuzzleUtils.TYPE_333_FMC.equals(type)) continue;
            if (PracticeEvents.needsSetup(type) && TwistyTimer.getDBHandler().getAllSubtypesFromType(type).isEmpty())
                continue;
            types.add(type);
            names.add(context.getString(PuzzleUtils.getPuzzleNameFromType(type)));
        }
        if (!types.contains(current)) {
            names.add(current);
            types.add(current);
        }
        new PracticeMenu(context).setTitle(R.string.move_selected)
                .setItems(names.toArray(new String[0]), (dialog, index) -> {
                    String type = types.get(index);
                    List<String> categories = TwistyTimer.getDBHandler().getAllSubtypesFromType(type);
                    var labels = new ArrayList<String>();
                    for (String category : categories) labels.add(PracticeEvents.categoryLabel(context, type, category));
                    if (!PracticeEvents.needsSetup(type)) labels.add("+ New category");
                    new PracticeMenu(context).setTitle(R.string.target_category)
                            .setItems(labels.toArray(new String[0]), (picker, position) -> {
                                if (position < categories.size()) {
                                    moveTo(ids, type, categories.get(position));
                                    changed.run();
                                } else {
                                    ThemeUtils.roundAndShowDialog(context, new TimerDialog(context)
                                            .title(R.string.target_category)
                                            .input("", "", false, (d, text) -> {
                                                if (text.toString().trim().isEmpty()) return;
                                                moveTo(ids, type, text.toString().trim());
                                                changed.run();
                                            }));
                                }
                            }).show();
                }).show();
    }

    public static void moveTo(List<Long> ids, String type, String category) {
        SQLiteDatabase db = TwistyTimer.getDBHandler().getWritableDatabase();
        init(db);
        db.beginTransaction();
        try {
            for (long id : ids) {
                db.execSQL("DELETE FROM members WHERE solve=? AND EXISTS(SELECT 1 FROM times "
                        + "WHERE _id=? AND (type!=? OR subtype!=?))", new Object[]{id, id, type, category});
                db.execSQL("UPDATE times SET type=?, subtype=? WHERE _id=? AND penalty!=?",
                        new Object[]{type, category, id, PuzzleUtils.PENALTY_HIDETIME});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public static void sessions(Context context, String type, String category, Runnable changed) {
        SQLiteDatabase db = TwistyTimer.getDBHandler().getWritableDatabase();
        init(db);
        List<String> names = new ArrayList<>();
        names.add("+ Save current session and start fresh");
        try (var cursor = db.rawQuery("SELECT name FROM sessions WHERE type=? AND category=? ORDER BY name",
                new String[]{type, category})) {
            while (cursor.moveToNext()) names.add(cursor.getString(0));
        }
        new PracticeMenu(context).setTitle(R.string.named_session)
                .setItems(names.toArray(new String[0]), (dialog, index) -> {
                    if (index == 0) {
                        ThemeUtils.roundAndShowDialog(context, new TimerDialog(context)
                                .title(R.string.named_session)
                                .input("", "", false, (d, text) -> {
                                    String name = text.toString().trim();
                                    if (name.isEmpty() || names.contains(name)) return;
                                    changeSession(db, type, category, name, true);
                                    changed.run();
                                }));
                    } else {
                        new PracticeMenu(context).setTitle(names.get(index))
                                .setMessage("Archive current solves and resume this session?")
                                .setNegativeButton(android.R.string.cancel, null)
                                .setPositiveButton(android.R.string.ok, (d, which) -> {
                                    changeSession(db, type, category, names.get(index), false);
                                    changed.run();
                                }).show();
                    }
                }).show();
    }

    private static void init(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sessions (id INTEGER PRIMARY KEY, name TEXT, "
                + "type TEXT, category TEXT, UNIQUE(type, category, name))");
        db.execSQL("CREATE TABLE IF NOT EXISTS members (solve INTEGER PRIMARY KEY, stamp INTEGER, session INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS active_sessions (type TEXT, category TEXT, "
                + "session INTEGER, PRIMARY KEY(type, category))");
        db.execSQL("CREATE TRIGGER IF NOT EXISTS remove_member AFTER DELETE ON times "
                + "BEGIN DELETE FROM members WHERE solve=OLD._id; END");
    }

    public static void changeSession(SQLiteDatabase db, String type, String category, String name, boolean save) {
        init(db);
        db.beginTransaction();
        try {
            Object[] key = {type, category, name};
            String session = "(SELECT id FROM sessions WHERE type=? AND category=? AND name=?)";
            String scope = "type=? AND subtype=? AND penalty!=" + PuzzleUtils.PENALTY_HIDETIME;
            if (!save) {
                // Keep solves added after a named session was resumed.
                db.execSQL("INSERT OR IGNORE INTO members SELECT _id,date,"
                        + "(SELECT session FROM active_sessions WHERE type=? AND category=?)"
                        + " FROM times WHERE " + scope + " AND history=0"
                        + " AND EXISTS(SELECT 1 FROM active_sessions WHERE type=? AND category=?)",
                        new Object[]{type, category, type, category, type, category});
            }
            if (save) {
                db.execSQL("INSERT INTO sessions(type,category,name) VALUES(?,?,?)", key);
                db.execSQL("INSERT OR REPLACE INTO members SELECT _id,date," + session
                        + " FROM times WHERE " + scope + " AND history=0",
                        new Object[]{type, category, name, type, category});
            }
            db.execSQL("DELETE FROM active_sessions WHERE type=? AND category=?", new Object[]{type, category});
            db.execSQL("UPDATE times SET history=1 WHERE " + scope + " AND history=0",
                    new Object[]{type, category});
            if (!save) {
                db.execSQL("INSERT INTO active_sessions SELECT type,category,id FROM sessions"
                        + " WHERE type=? AND category=? AND name=?", key);
                db.execSQL("UPDATE times SET history=0 WHERE " + scope
                        + " AND EXISTS(SELECT 1 FROM members WHERE solve=times._id AND stamp=times.date AND session="
                        + session + ")", new Object[]{type, category, type, category, name});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
