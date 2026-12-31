package com.aricneto.twistytimer.fragment.dialog;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.aricneto.twistytimer.layout.ActionMenu;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.DialogFragment;

import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.listener.DialogListener;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.MoveCount;
import com.aricneto.twistytimer.utils.PracticeMenu;
import com.aricneto.twistytimer.utils.TTIntent;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.aricneto.twistytimer.watcher.SolveTimeNumberTextWatcher;

import org.joda.time.DateTime;


import static com.aricneto.twistytimer.utils.TTIntent.ACTION_GENERATE_SCRAMBLE;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIME_ADDED;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIME_ADDED_MANUALLY;
import static com.aricneto.twistytimer.utils.TTIntent.CATEGORY_TIME_DATA_CHANGES;
import static com.aricneto.twistytimer.utils.TTIntent.CATEGORY_UI_INTERACTIONS;
import static com.aricneto.twistytimer.utils.TTIntent.broadcast;

/**
 * Shows the algList dialog
 */
public class AddTimeDialog extends DialogFragment {


    AppCompatEditText timeEditText;

    View moreButton;

    AppCompatCheckBox useCurrentScramble;

    View saveButton;

    private DialogListener  dialogListener;

    private String currentPuzzle;
    private String currentScramble;
    private String currentPuzzleSubtype;

    private int mCurrentPenalty = PuzzleUtils.NO_PENALTY;
    private String mCurrentComment = "";

    private Context mContext;

    @SuppressLint("RestrictedApi")
    private View.OnClickListener clickListener = new View.OnClickListener() {
        @Override
        public void onClick(View view) {

            switch (view.getId()) {
                case R.id.button_save:
                    boolean fmc = PuzzleUtils.TYPE_333_FMC.equals(currentPuzzle);
                    String entry = timeEditText.getText().toString();
                    if (!entry.isEmpty() || fmc && mCurrentPenalty == PuzzleUtils.PENALTY_DNF) {
                        final long time;
                        try {
                            time = fmc ? (entry.isEmpty() ? 0 : MoveCount.parse(entry))
                                    : PuzzleUtils.parseAddedTime(entry);
                        } catch (NumberFormatException invalid) {
                            timeEditText.setError(getString(fmc ? R.string.invalid_move_count : R.string.invalid_time));
                            break;
                        }
                        int penalty = 1000 * PuzzleUtils.penaltySeconds(mCurrentPenalty);
                        if ((time <= 0 && !(fmc && mCurrentPenalty == PuzzleUtils.PENALTY_DNF))
                                || time > Integer.MAX_VALUE - penalty) {
                            timeEditText.setError(getString(R.string.invalid_time));
                            break;
                        }
                        final Solve solve = new Solve(
                                (int) time + penalty,
                                currentPuzzle,
                                currentPuzzleSubtype,
                                new DateTime().getMillis(),
                                useCurrentScramble.isChecked() ? currentScramble : "",
                                mCurrentPenalty,
                                mCurrentComment,
                                false);

                        solve.setId(TwistyTimer.getDBHandler().addSolve(solve));
                        // The receiver might be able to use the new solve and avoid
                        // accessing the database.
                        new TTIntent.BroadcastBuilder(CATEGORY_UI_INTERACTIONS, ACTION_TIME_ADDED_MANUALLY)
                                .solve(solve)
                                .broadcast();

                        // Generate new scramble
                        if (com.aricneto.twistytimer.utils.Prefs.getPrefs().getBoolean("continuousEntry", false)) {
                            timeEditText.setText("");
                            mCurrentPenalty = PuzzleUtils.NO_PENALTY;
                            mCurrentComment = "";
                            useCurrentScramble.setChecked(false);
                            timeEditText.requestFocus();
                            break;
                        }
                        broadcast(CATEGORY_UI_INTERACTIONS, ACTION_GENERATE_SCRAMBLE);

                        dismiss();
                    } else {
                        dismiss();
                    }
                    break;
                case R.id.button_more:
                    ActionMenu popupMenu = new ActionMenu(moreButton, R.menu.menu_add_time_options, android.graphics.Color.WHITE);
                    popupMenu.setOnMenuItemClickListener(item -> {
                        switch (item.getItemId()) {
                            case R.id.penalty:
                                if (PuzzleUtils.TYPE_333_FMC.equals(currentPuzzle)) {
                                    new PracticeMenu(mContext).setTitle(R.string.select_penalty)
                                            .setSingleChoiceItems(R.array.fmc_penalties,
                                                    mCurrentPenalty == PuzzleUtils.PENALTY_DNF ? 1 : 0,
                                                    (dialog, which) -> {
                                                        mCurrentPenalty = which == 1 ? PuzzleUtils.PENALTY_DNF
                                                                : PuzzleUtils.NO_PENALTY;
                                                        dialog.dismiss();
                                                    }).show();
                                    break;
                                }
                                ThemeUtils.roundAndShowDialog(mContext, new TimerDialog(mContext)
                                        .title(R.string.select_penalty)
                                        .singleChoice(R.array.array_penalties, mCurrentPenalty, which -> {
                                            switch (which) {
                                                default:
                                                    mCurrentPenalty = which;
                                                    break;
                                                case 0: // No penalty
                                                    mCurrentPenalty = PuzzleUtils.NO_PENALTY;
                                                    break;
                                                case 1: // +2
                                                    mCurrentPenalty = PuzzleUtils.PENALTY_PLUSTWO;
                                                    break;
                                                case 2: // DNF
                                                    mCurrentPenalty = PuzzleUtils.PENALTY_DNF;
                                                    break;
                                            }
                                        })
                                        .negativeText(R.string.action_cancel));
                                break;
                            case R.id.comment:
                                TimerDialog dialog = ThemeUtils.roundDialog(mContext, new TimerDialog(mContext)
                                        .title(R.string.edit_comment)
                                        .input("", mCurrentComment, (dialog1, input) -> {
                                            mCurrentComment = input.toString();
                                        })
                                        .inputType(InputType.TYPE_TEXT_FLAG_MULTI_LINE)
                                        .positiveText(R.string.action_done)
                                        .negativeText(R.string.action_cancel));
                                EditText editText = dialog.getInputEditText();
                                if (editText != null) {
                                    editText.setSingleLine(false);
                                    editText.setLines(3);
                                    editText.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
                                    editText.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
                                }
                                dialog.show();
                                break;
                        }
                        return true;
                    });

                    popupMenu.show();
                    break;
            }
        }
    };

    public static AddTimeDialog newInstance(String currentPuzzle, String currentPuzzleSubtype, String currentScramble) {
        AddTimeDialog timeDialog = new AddTimeDialog();
        Bundle args = new Bundle();
        args.putString("puzzle", currentPuzzle);
        args.putString("category", currentPuzzleSubtype);
        args.putString("scramble", currentScramble);
        timeDialog.setArguments(args);
        return timeDialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        currentPuzzle = getArguments().getString("puzzle");
        currentPuzzleSubtype = getArguments().getString("category");
        currentScramble = getArguments().getString("scramble");
        mContext = getContext();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        requireDialog().requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = inflater.inflate(R.layout.dialog_add_time, container);
        this.timeEditText = dialogView.findViewById(R.id.edit_text_time);
        this.moreButton = dialogView.findViewById(R.id.button_more);
        this.useCurrentScramble = dialogView.findViewById(R.id.check_scramble);
        this.saveButton = dialogView.findViewById(R.id.button_save);

        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        saveButton.setOnClickListener(clickListener);
        moreButton.setOnClickListener(clickListener);
        if (PuzzleUtils.TYPE_333_FMC.equals(currentPuzzle)) {
            ((android.widget.TextView) dialogView.findViewById(R.id.nameText)).setText(R.string.enter_moves);
            timeEditText.setHint(R.string.fmc_moves_label);
        } else {
            timeEditText.addTextChangedListener(new SolveTimeNumberTextWatcher());
        }

        // Focus on editText and request keyboard
        timeEditText.requestFocus();

        EditText field = timeEditText;
        InputMethodManager keyboard = mContext.getSystemService(InputMethodManager.class);
        if (keyboard != null) {
            field.postDelayed(() -> {
                if (timeEditText == field && field.isAttachedToWindow()) {
                    keyboard.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT);
                }
            }, 400);
        }

        return dialogView;
    }

    public void setDialogListener(DialogListener listener) {
        dialogListener = listener;
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);

        // Hide keyboard
        try {
            ((InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(timeEditText.getWindowToken(), 0);
        } catch (Exception e) {
            Log.e("AddTimeDialog", "Error hiding keyboard: " + e);
        }

        if (dialogListener != null)
            dialogListener.onDismissDialog();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        timeEditText = null;
        moreButton = null;
        useCurrentScramble = null;
        saveButton = null;
    }
}
