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

    public static void pick(Context context, DialogListenerMessage listener) {
        String[] titles = {context.getString(R.string.blind_333), context.getString(R.string.blind_444),
                context.getString(R.string.blind_555), context.getString(R.string.multi_blind),
                context.getString(R.string.practice_manual), context.getString(R.string.practice_algorithms)};
        String[] puzzles = {PuzzleUtils.TYPE_333, PuzzleUtils.TYPE_444, PuzzleUtils.TYPE_555,
                PuzzleUtils.TYPE_333};
        new PracticeMenu(context).setTitle(R.string.practice_settings)
                .setItems(titles, (dialog, index) -> {
                    if (index == 4) {
                        ThemeUtils.roundAndShowDialog(context, new TimerDialog(context)
                                .title(R.string.practice_settings)
                                .input("Puzzle name (manual scrambles)", "", false, (d, name) -> {
                                    if (!name.toString().trim().isEmpty())
                                        select(context, listener, PuzzleUtils.TYPE_333,
                                                "Custom / " + name.toString().trim(), false);
                                }));
                    } else if (index == 5) {
                        PracticeAlgorithms.pick(context, listener);
                    } else if (index == 3) {
                        ThemeUtils.roundAndShowDialog(context, new TimerDialog(context)
                                .title(R.string.multi_blind).input("Number of cubes", "3", false, (d, n) -> {
                                    try {
                                        int count = Integer.parseInt(n.toString());
                                        if (count >= 2 && count <= 99)
                                            select(context, listener, puzzles[index], "Multi-blind / " + count, true);
                                    } catch (NumberFormatException invalid) {
                                        android.widget.Toast.makeText(context, "Enter 2-99", android.widget.Toast.LENGTH_SHORT).show();
                                    }
                                }).inputType(android.text.InputType.TYPE_CLASS_NUMBER));
                    } else {
                        select(context, listener, puzzles[index], titles[index], true);
                    }
                }).show();
    }

    static void select(Context context, DialogListenerMessage listener, String type, String name, boolean blind) {
        var handler = TwistyTimer.getDBHandler();
        if (!handler.getAllSubtypesFromType(type).contains(name))
            handler.addSolve(new Solve(1, type, name, 0L, "", PuzzleUtils.PENALTY_HIDETIME, "", true));
        Prefs.getPrefs().edit().putString(context.getString(R.string.pk_last_used_category) + type, name)
                .putBoolean("blind." + type + "." + name, blind).apply();
        if (listener != null) listener.onUpdateDialog(type);
    }

    public static void recordResult(Context context, Solve solve) {
        int attempts = count(solve.getSubtype());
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

    public static boolean blindfolded(String puzzle, String category) {
        return Prefs.getPrefs().getBoolean("blind." + puzzle + "." + category,
                category.startsWith("Multi-blind / ") || category.matches("[345]x[345] blindfolded"));
    }

    public static boolean isManual(String category) {
        return category.startsWith("Custom / ");
    }

    public static int count(String category) {
        if (category == null || !category.startsWith("Multi-blind / ")) return 1;
        try {
            int count = Integer.parseInt(category.substring(category.lastIndexOf(' ') + 1));
            return count >= 2 && count <= 99 ? count : 1;
        } catch (NumberFormatException invalid) {
            return 1;
        }
    }
}
