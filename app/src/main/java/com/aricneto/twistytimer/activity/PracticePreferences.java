package com.aricneto.twistytimer.activity;

import com.aricneto.twistytimer.utils.PracticeMenu;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.database.BackupJob;
import com.aricneto.twistytimer.database.PracticeExchange;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistytimer.utils.ThemeUtils;

final class PracticePreferences {
    private static final int TREE = 810;
    private static final int IMPORT = 811;
    private static final java.util.concurrent.ExecutorService IO = java.util.concurrent.Executors.newSingleThreadExecutor();

    private PracticePreferences() {}

    static void bind(PreferenceFragmentCompat screen) {
        Context context = screen.requireContext();
        Preference backup = screen.findPreference("practiceBackup");
        if (backup == null) return;
        Preference appearance = screen.findPreference("appearanceMode");
        if (appearance != null) {
            appearance.setOnPreferenceChangeListener((preference, value) -> {
                screen.requireView().post(() -> {
                    if (screen.isAdded()) screen.requireActivity().recreate();
                });
                return true;
            });
        }
        for (String key : new String[]{"tempo", "stages"}) {
            androidx.preference.EditTextPreference entry = screen.findPreference(key);
            if (entry == null) continue;
            entry.setSummaryProvider(androidx.preference.EditTextPreference.SimpleSummaryProvider.getInstance());
            entry.setOnBindEditTextListener(field -> field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER));
            entry.setOnPreferenceChangeListener((preference, raw) -> {
                int low = key.equals("tempo") ? 0 : 1;
                int high = key.equals("tempo") ? 300 : 99;
                try {
                    int value = Integer.parseInt(raw.toString());
                    if (value >= low && value <= high) return true;
                } catch (NumberFormatException invalid) {
                    // Explain the supported range below.
                }
                android.widget.Toast.makeText(context, "Enter " + low + "-" + high, android.widget.Toast.LENGTH_SHORT).show();
                return false;
            });
        }
        backup.setOnPreferenceClickListener(p -> {
            var prefs = Prefs.getPrefs();
            String path = prefs.getString("practiceFolder", null);
            long last = prefs.getLong("lastPracticeSync", 0);
            String summary = (path == null ? "Choose a dedicated folder shared between devices." : Uri.decode(path))
                    + "\nDaily snapshots run when the device is idle. They include times, comments and algorithm edits. Other devices add missing solves "
                    + "to history. Edits and deletions stay local. Files are readable by everyone with access to the folder."
                    + (last > 0 ? "\nLast backup: " + new java.util.Date(last) : "");
            new PracticeMenu(context).setTitle("Backups and sync").setMessage(summary)
                    .setPositiveButton("Choose folder", (d,i) -> screen.startActivityForResult(
                            new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION), TREE))
                    .setNegativeButton("Disable", (d,i) -> {
                        BackupJob.schedule(context, false);
                        prefs.edit().remove("practiceFolder").remove("lastPracticeSync").apply();
                        release(context, path);
                    })
                    .setNeutralButton("Sync now", (d,i) -> run(screen, null)).show();
            return true;
        });
        screen.findPreference("practiceImport").setOnPreferenceClickListener(p -> {
            screen.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                    .addCategory(Intent.CATEGORY_OPENABLE), IMPORT);
            return true;
        });
        screen.findPreference("practiceColors").setOnPreferenceClickListener(p -> {
            String[] labels = {"Timer background", "Timer digits", "Puzzle stickers", "Reset timer colors"};
            new PracticeMenu(context).setTitle("Colors").setItems(labels, (d, which) -> {
                if (which == 2) {
                    String[] puzzles = new String[12];
                    for (int i = 0; i < puzzles.length; i++)
                        puzzles[i] = context.getString(PuzzleUtils.getPuzzleNameFromType(PuzzleUtils.getPuzzleInPosition(i)));
                    new PracticeMenu(context).setItems(puzzles, (dialog, index) -> {
                        String type = PuzzleUtils.getPuzzleInPosition(index);
                        var palette = new com.aricneto.twistytimer.utils.ScrambleGenerator(type)
                                .getPuzzle().getDefaultColorScheme();
                        var keys = new java.util.ArrayList<>(palette.keySet());
                        java.util.Collections.sort(keys);
                        String[] faces = new String[keys.size() + 1];
                        for (int face = 0; face < keys.size(); face++) {
                            String key = keys.get(face);
                            faces[face] = key + "   " + palette.get(key).toHex();
                        }
                        faces[keys.size()] = "Use default palette";
                        new PracticeMenu(context).setTitle(puzzles[index]).setItems(faces, (picker, face) -> {
                            if (face == keys.size()) {
                                Prefs.getPrefs().edit().putBoolean("palette." + type, false).apply();
                            } else color(context, "sticker." + type + "." + keys.get(face), type);
                        }).show();
                    }).show();
                } else if (which == 3) {
                    Prefs.getPrefs().edit().remove("timerBackground").remove("timerDigits").apply();
                } else color(context, which == 0 ? "timerBackground" : "timerDigits", null);
            }).show();
            return true;
        });
    }

    private static void color(Context context, String key, String type) {
        var prefs = Prefs.getPrefs();
        String initial = type == null ? String.format(java.util.Locale.US,"%06X", prefs.getInt(key,0) & 0xffffff)
                : prefs.getString(key, "");
        ThemeUtils.roundAndShowDialog(context, new TimerDialog(context).title(R.string.practice_settings)
                .input("RGB hex, e.g. 0088FF", initial, false, (dialog, input) -> {
                    String hex = input.toString().trim().replace("#", "");
                    if (!hex.matches("[0-9a-fA-F]{6}")) {
                        android.widget.Toast.makeText(context,"Enter six hexadecimal digits", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (type == null) prefs.edit().putInt(key, android.graphics.Color.parseColor("#" + hex)).apply();
                    else prefs.edit().putString(key,hex).putBoolean("palette." + type,true).apply();
                }));
    }

    private static void release(Context context, String path) {
        if (path == null) return;
        try {
            context.getContentResolver().releasePersistableUriPermission(Uri.parse(path),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (SecurityException revoked) {
            android.util.Log.i("Practice", "Permission already removed");
        }
    }

    static void result(PreferenceFragmentCompat screen, int code, Intent data) {
        if (data == null || data.getData() == null || (code != TREE && code != IMPORT)) return;
        Context context = screen.requireContext();
        Uri uri = data.getData();
        if (code == TREE) {
            try {
                context.getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                String previous = Prefs.getPrefs().getString("practiceFolder", null);
                Prefs.getPrefs().edit().putString("practiceFolder", uri.toString()).apply();
                if (!uri.toString().equals(previous)) release(context, previous);
                BackupJob.schedule(context, true);
                run(screen, null);
            } catch (SecurityException failure) {
                android.widget.Toast.makeText(context, "Choose a writable folder", android.widget.Toast.LENGTH_LONG).show();
            }
        } else {
            new PracticeMenu(context).setTitle("Import solves?")
                    .setMessage("Snapshots preserve sessions and archives. csTimer solves enter history. Existing solves are kept. Matching times or matching scrambles at the same timestamp are skipped.")
                    .setNeutralButton("Also restore algorithms", (d,i) ->
                            new PracticeMenu(context).setTitle("Replace local algorithm edits and progress?")
                                    .setMessage("Use only with a CubiX Timer snapshot.")
                                    .setPositiveButton(android.R.string.ok,(confirm,which) -> run(screen, uri, true))
                                    .setNegativeButton(android.R.string.cancel,null).show())
                    .setPositiveButton(android.R.string.ok, (d,i) -> run(screen, uri))
                    .setNegativeButton(android.R.string.cancel, null).show();
        }
    }

    private static void run(PreferenceFragmentCompat screen, Uri uri) {
        run(screen, uri, false);
    }

    private static void run(PreferenceFragmentCompat screen, Uri uri, boolean algorithms) {
        Context app = screen.requireContext().getApplicationContext();
        IO.execute(() -> {
            String message;
            try {
                int count;
                if (uri == null) count = PracticeExchange.sync(app);
                else {
                    var data = PracticeExchange.read(app, uri);
                    if (data.has("version") && data.has("times")) {
                        count = PracticeExchange.restore(data, algorithms);
                    } else {
                        count = PracticeExchange.merge(PracticeExchange.csTimer(data));
                    }
                }
                message = (uri == null ? "Backup verified. " : "") + count + " solves added";
                com.aricneto.twistytimer.utils.TTIntent.broadcast(
                        com.aricneto.twistytimer.utils.TTIntent.CATEGORY_TIME_DATA_CHANGES,
                        com.aricneto.twistytimer.utils.TTIntent.ACTION_TIMES_MODIFIED);
            } catch (Exception failure) {
                message = "Could not finish. Check the folder or file format.";
                android.util.Log.w("Practice", "Transfer failed", failure);
            }
            String result = message;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                    android.widget.Toast.makeText(app,result,android.widget.Toast.LENGTH_LONG).show());
        });
    }
}
