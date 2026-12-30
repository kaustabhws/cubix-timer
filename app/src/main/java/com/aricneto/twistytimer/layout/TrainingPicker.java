package com.aricneto.twistytimer.layout;

import com.aricneto.twistytimer.utils.PracticeMenu;

import android.widget.LinearLayout;
import androidx.appcompat.widget.AppCompatTextView;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.puzzle.TrainingOrientation;
import com.aricneto.twistytimer.utils.Prefs;

public final class TrainingPicker {
    private final LinearLayout row;
    private final Runnable refresh;
    private TrainingOrientation orientation = TrainingOrientation.read(Prefs.getPrefs());

    public TrainingPicker(LinearLayout row, Runnable refresh) {
        this.row = row;
        this.refresh = refresh;
        row.setVisibility(android.view.View.VISIBLE);
        render();
    }

    private void render() {
        row.removeAllViews();
        addChoice(true, orientation.top);
        addChoice(false, orientation.front);
        Cube preview = new Cube(row.getContext());
        preview.setCubeState(orientation.diagram("XGGGXOYYYROYYYROYYYRXBBBX"));
        int size = Math.round(56 * row.getResources().getDisplayMetrics().density);
        row.addView(preview, size, size);
    }

    private void addChoice(boolean top, char face) {
        AppCompatTextView button = new AppCompatTextView(row.getContext());
        button.setBackgroundResource(R.drawable.card_button_accent);
        button.setGravity(android.view.Gravity.CENTER);
        button.setTextSize(14);
        String[] names = row.getResources().getStringArray(R.array.training_faces);
        int index = TrainingOrientation.FACES.indexOf(face);
        int title = top ? R.string.training_top : R.string.training_front;
        button.setText(row.getResources().getString(title) + " - " + names[index]);
        button.setOnClickListener(v -> {
            String options = top ? TrainingOrientation.FACES : TrainingOrientation.FACES
                    .replace(String.valueOf(orientation.top), "")
                    .replace(String.valueOf(TrainingOrientation.opposite(orientation.top)), "");
            String[] labels = new String[options.length()];
            for (int i = 0; i < labels.length; i++)
                labels[i] = names[TrainingOrientation.FACES.indexOf(options.charAt(i))];
            new PracticeMenu(row.getContext())
                    .setTitle(title)
                    .setSingleChoiceItems(labels, options.indexOf(face), (dialog, which) -> {
                        char up = top ? options.charAt(which) : orientation.top;
                        char front = top ? orientation.front : options.charAt(which);
                        if (up == front || TrainingOrientation.opposite(up) == front) front = orientation.top;
                        orientation = new TrainingOrientation(up, front);
                        orientation.save();
                        render();
                        refresh.run();
                        dialog.dismiss();
                    }).show();
        });
        float density = row.getResources().getDisplayMetrics().density;
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, Math.round(48 * density), 1);
        params.setMarginEnd(Math.round(8 * density));
        row.addView(button, params);
    }
}
