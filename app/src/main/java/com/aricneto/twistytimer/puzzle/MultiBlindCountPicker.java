package com.aricneto.twistytimer.puzzle;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.PracticeMenu;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.aricneto.twistytimer.utils.TimerDialog;

import java.util.List;
import java.util.TreeSet;
import java.util.function.IntConsumer;

final class MultiBlindCountPicker {
    private static final List<Integer> PRESETS = List.of(2, 3, 5, 10, 15, 20, 30);

    private MultiBlindCountPicker() {}

    static void show(Context context, IntConsumer onSelected) {
        String type = PuzzleUtils.TYPE_MULTI_BLD;
        String category = Prefs.getPrefs().getString(context.getString(R.string.pk_last_used_category) + type, "");
        int saved = PracticeEvents.count(type, category);
        int current = saved > 1 ? saved : PracticeEvents.DEFAULT_MULTI_BLIND_COUNT;
        TreeSet<Integer> options = new TreeSet<>(PRESETS);
        options.add(current);
        List<Integer> counts = List.copyOf(options);
        CharSequence[] labels = new CharSequence[counts.size() + 1];
        for (int i = 0; i < counts.size(); i++) {
            int cubes = counts.get(i);
            labels[i] = context.getResources().getQuantityString(R.plurals.practice_cubes, cubes, cubes);
        }
        labels[counts.size()] = context.getText(R.string.multi_custom_count);

        int selected = current;
        new PracticeMenu(context).setTitle(R.string.multi_choose_count)
                .setSingleChoiceItems(labels, counts.indexOf(selected), (dialog, which) -> {
                    dialog.dismiss();
                    if (which == counts.size()) showCustom(context, selected, onSelected);
                    else onSelected.accept(counts.get(which));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showCustom(Context context, int current, IntConsumer onSelected) {
        TimerDialog dialog = ThemeUtils.roundDialog(context, new TimerDialog(context)
                .title(R.string.multi_custom_count)
                .input(context.getString(R.string.practice_cube_count), String.valueOf(current),
                        false, (ignored, input) -> {})
                .inputType(InputType.TYPE_CLASS_NUMBER));
        dialog.show();
        EditText field = dialog.getInputEditText();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            int cubes = 0;
            try {
                cubes = Integer.parseInt(field.getText().toString().trim());
            } catch (NumberFormatException ignored) {
                // The same validation message covers non-numeric and out-of-range inputs.
            }
            if (cubes < 2 || cubes > 99) {
                field.setError(context.getText(R.string.practice_invalid_cube_count));
                return;
            }
            dialog.dismiss();
            onSelected.accept(cubes);
        });
    }
}
