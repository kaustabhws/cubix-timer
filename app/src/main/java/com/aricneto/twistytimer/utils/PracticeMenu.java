package com.aricneto.twistytimer.utils;

import android.content.Context;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import com.aricneto.twistify.R;

/** Native list selection and keyboard behavior with the timer dialog surface and depth. */
public final class PracticeMenu extends AlertDialog.Builder {
    public PracticeMenu(Context context) {
        super(context);
    }

    @Override public AlertDialog create() {
        AlertDialog dialog = super.create();
        dialog.getWindow().setBackgroundDrawable(ContextCompat.getDrawable(
                getContext(), R.drawable.outline_background_card_smoother));
        dialog.setOnShowListener(d -> DialogDepth.attach(dialog));
        return dialog;
    }
}
