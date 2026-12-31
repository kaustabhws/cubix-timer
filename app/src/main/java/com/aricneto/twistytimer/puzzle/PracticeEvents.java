package com.aricneto.twistytimer.puzzle;

import com.aricneto.twistytimer.utils.PracticeMenu;

import android.content.Context;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.listener.DialogListenerMessage;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.aricneto.twistytimer.utils.TimerDialog;

public final class PracticeEvents {
    private PracticeEvents() {}

    public static final int DEFAULT_MULTI_BLIND_COUNT = 3;
    private static final String MULTI_PREFIX = "Multi-blind / ";
    private static final String CUSTOM_PREFIX = "Custom / ";
    private static final String ALGORITHM_PREFIX = "Practice / ";

    public static boolean needsSetup(String type) {
        return PuzzleUtils.TYPE_MULTI_BLD.equals(type) || PuzzleUtils.TYPE_CUSTOM.equals(type)
                || PuzzleUtils.TYPE_ALGORITHM_PRACTICE.equals(type);
    }

    public static void open(Context context, String type, DialogListenerMessage listener) {
        if (!needsSetup(type) || PuzzleUtils.TYPE_MULTI_BLD.equals(type)) {
            listener.onUpdateDialog(type);
            return;
        }

        var categories = TwistyTimer.getDBHandler().getAllSubtypesFromType(type);
        if (categories.isEmpty()) {
            configure(context, type, listener);
            return;
        }

        var labels = new java.util.ArrayList<CharSequence>();
        for (String category : categories) labels.add(categoryLabel(context, type, category));
        labels.add(context.getText(switch (type) {
            case PuzzleUtils.TYPE_CUSTOM -> R.string.practice_configure_custom;
            default -> R.string.practice_configure_algorithms;
        }));
        new PracticeMenu(context).setTitle(PuzzleUtils.getPuzzleNameFromType(type))
                .setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
                    if (which == categories.size()) configure(context, type, listener);
                    else select(context, listener, type, categories.get(which));
                }).show();
    }

    public static void configure(Context context, String type, DialogListenerMessage listener) {
        switch (type) {
            case PuzzleUtils.TYPE_MULTI_BLD -> MultiBlindCountPicker.show(context,
                    cubes -> select(context, listener, type, MULTI_PREFIX + cubes));
            case PuzzleUtils.TYPE_CUSTOM -> ThemeUtils.roundAndShowDialog(context,
                    new TimerDialog(context).title(R.string.practice_manual)
                            .input(context.getString(R.string.practice_custom_name), "", false, (dialog, input) -> {
                                String name = input.toString().trim();
                                if (!name.isEmpty()) select(context, listener, type, CUSTOM_PREFIX + name);
                            }));
            case PuzzleUtils.TYPE_ALGORITHM_PRACTICE -> PracticeAlgorithms.pick(context, listener);
        }
    }

    public static String restoreMultiBlindCategory(Context context, String saved, java.util.List<String> categories) {
        if (count(saved) > 1 && categories.contains(saved)) return saved;
        String category = categories.stream().filter(value -> count(value) > 1).findFirst()
                .orElse(MULTI_PREFIX + DEFAULT_MULTI_BLIND_COUNT);
        rememberSelection(context, PuzzleUtils.TYPE_MULTI_BLD, category);
        return category;
    }

    static void select(Context context, DialogListenerMessage listener, String type, String category) {
        rememberSelection(context, type, category);
        listener.onUpdateDialog(type);
    }

    private static void rememberSelection(Context context, String type, String category) {
        var handler = TwistyTimer.getDBHandler();
        if (!handler.getAllSubtypesFromType(type).contains(category))
            handler.addSolve(new Solve(1, type, category, 0L, "", PuzzleUtils.PENALTY_HIDETIME, "", true));
        Prefs.getPrefs().edit().putString(context.getString(R.string.pk_last_used_category) + type, category).apply();
    }

    public static String categoryLabel(Context context, String type, String category) {
        if (PuzzleUtils.TYPE_MULTI_BLD.equals(type) && count(category) > 1) {
            int cubes = count(category);
            return context.getResources().getQuantityString(R.plurals.practice_cubes, cubes, cubes);
        }
        if (PuzzleUtils.TYPE_CUSTOM.equals(type) && category.startsWith(CUSTOM_PREFIX))
            return category.substring(CUSTOM_PREFIX.length());
        if (PuzzleUtils.TYPE_ALGORITHM_PRACTICE.equals(type) && category.startsWith(ALGORITHM_PREFIX))
            return category.substring(ALGORITHM_PREFIX.length());
        return category;
    }

    public static String customCategory(String name) {
        return CUSTOM_PREFIX + name;
    }

    /** Read identifiers used by releases that stored practice as cube categories. */
    public static String legacyType(String type, String category) {
        if (type == null || category == null) return type;
        return switch (type) {
            case PuzzleUtils.TYPE_333 -> {
                if (category.equals("3x3 blindfolded")) yield PuzzleUtils.TYPE_333_BLD;
                if (count(category) > 1) yield PuzzleUtils.TYPE_MULTI_BLD;
                if (category.startsWith(CUSTOM_PREFIX)) yield PuzzleUtils.TYPE_CUSTOM;
                if (category.startsWith(ALGORITHM_PREFIX)) yield PuzzleUtils.TYPE_ALGORITHM_PRACTICE;
                yield type;
            }
            case PuzzleUtils.TYPE_222 -> category.startsWith(ALGORITHM_PREFIX)
                    ? PuzzleUtils.TYPE_ALGORITHM_PRACTICE : type;
            case PuzzleUtils.TYPE_444 -> category.equals("4x4 blindfolded") ? PuzzleUtils.TYPE_444_BLD : type;
            case PuzzleUtils.TYPE_555 -> category.equals("5x5 blindfolded") ? PuzzleUtils.TYPE_555_BLD : type;
            default -> type;
        };
    }

    public static void recordResult(Context context, Solve solve) {
        int attempts = count(solve.getPuzzle(), solve.getSubtype());
        ThemeUtils.roundAndShowDialog(context, new TimerDialog(context).title(R.string.multi_blind)
                .input("Cubes solved out of " + attempts, "", false, (d, result) -> {
                    try {
                        int solved = Integer.parseInt(result.toString());
                        if (solved < 0 || solved > attempts) throw new NumberFormatException();
                        int points = solved * 2 - attempts;
                        String note = solved + "/" + attempts + " (" + points + " points)";
                        solve.setComment(note + (solve.getComment().isEmpty() ? "" : "\n" + solve.getComment()));
                        TwistyTimer.getDBHandler().updateSolve(solve);
                        com.aricneto.twistytimer.utils.TTIntent.broadcast(
                                com.aricneto.twistytimer.utils.TTIntent.CATEGORY_TIME_DATA_CHANGES,
                                com.aricneto.twistytimer.utils.TTIntent.ACTION_TIMES_MODIFIED);
                    } catch (NumberFormatException invalid) {
                        android.widget.Toast.makeText(context, "Enter 0-" + attempts, android.widget.Toast.LENGTH_SHORT).show();
                    }
                }).inputType(android.text.InputType.TYPE_CLASS_NUMBER));
    }

    public static boolean blindfolded(String type) {
        return switch (type) {
            case PuzzleUtils.TYPE_333_BLD, PuzzleUtils.TYPE_444_BLD, PuzzleUtils.TYPE_555_BLD,
                    PuzzleUtils.TYPE_MULTI_BLD -> true;
            default -> false;
        };
    }

    public static void migrateSelections(Context context) {
        var prefs = Prefs.getPrefs();
        String last = Prefs.getString(R.string.pk_last_used_puzzle, PuzzleUtils.TYPE_333);
        String key = context.getString(R.string.pk_last_used_category);
        var editor = prefs.edit();
        for (String type : java.util.List.of(PuzzleUtils.TYPE_222, PuzzleUtils.TYPE_333,
                PuzzleUtils.TYPE_444, PuzzleUtils.TYPE_555)) {
            String category = prefs.getString(key + type, "Normal");
            String event = legacyType(type, category);
            if (event.equals(type)) continue;
            editor.remove(key + type);
            if (!prefs.contains(key + event)) editor.putString(key + event, category);
            if (type.equals(last)) editor.putString(context.getString(R.string.pk_last_used_puzzle), event);
        }
        for (var entry : prefs.getAll().entrySet()) {
            String[] parts = entry.getKey().split("\\.", 3);
            if (parts.length != 3 || !parts[0].equals("queue") || !(entry.getValue() instanceof String queue))
                continue;
            String event = legacyType(parts[1], parts[2]);
            if (event.equals(parts[1])) continue;
            String eventKey = "queue." + event + "." + parts[2];
            if (!prefs.contains(eventKey)) editor.putString(eventKey, queue);
            editor.remove(entry.getKey());
        }
        editor.apply();
    }

    public static String cubeType(String type, String category) {
        return switch (type) {
            case PuzzleUtils.TYPE_333_OH, PuzzleUtils.TYPE_333_BLD, PuzzleUtils.TYPE_MULTI_BLD, PuzzleUtils.TYPE_333_FMC,
                    PuzzleUtils.TYPE_CUSTOM -> PuzzleUtils.TYPE_333;
            case PuzzleUtils.TYPE_444_BLD -> PuzzleUtils.TYPE_444;
            case PuzzleUtils.TYPE_555_BLD -> PuzzleUtils.TYPE_555;
            case PuzzleUtils.TYPE_ALGORITHM_PRACTICE ->
                    category.startsWith(ALGORITHM_PREFIX + "2x2") ? PuzzleUtils.TYPE_222 : PuzzleUtils.TYPE_333;
            default -> type;
        };
    }

    public static boolean isManual(String type) {
        return PuzzleUtils.TYPE_CUSTOM.equals(type);
    }

    public static int count(String type, String category) {
        return PuzzleUtils.TYPE_MULTI_BLD.equals(type) ? count(category) : 1;
    }

    private static int count(String category) {
        if (category == null || !category.startsWith(MULTI_PREFIX)) return 1;
        try {
            int count = Integer.parseInt(category.substring(category.lastIndexOf(' ') + 1));
            return count >= 2 && count <= 99 ? count : 1;
        } catch (NumberFormatException invalid) {
            return 1;
        }
    }
}
