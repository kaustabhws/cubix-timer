package com.aricneto.twistytimer.fragment.dialog;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.AsyncTask;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.aricneto.twistytimer.layout.ActionMenu;
import androidx.fragment.app.DialogFragment;
import android.text.Html;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.database.DatabaseHandler;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.listener.DialogListener;
import com.aricneto.twistytimer.utils.AnimUtils;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.MoveCount;
import com.aricneto.twistytimer.puzzle.PracticeEvents;
import com.aricneto.twistytimer.utils.ScrambleGenerator;
import com.aricneto.twistytimer.utils.TTIntent;
import com.aricneto.twistytimer.utils.ThemeUtils;

import org.joda.time.DateTime;


/**
 * Shows the timeList dialog
 */
public class TimeDialog extends DialogFragment {


    TextView timeText;
    TextView penaltyText;
    TextView dateText;
    TextView scrambleText;
    ImageView editButton;
    ImageView commentButton;
    TextView commentText;
    ImageView overflowButton;
    ImageView scrambleImage;

    private long            mId;
    private Solve           solve;
    private DialogListener  dialogListener;

    @SuppressLint("RestrictedApi")
    private View.OnClickListener clickListener = new View.OnClickListener() {
        @Override
        public void onClick(View view) {
            final DatabaseHandler dbHandler = TwistyTimer.getDBHandler();

            switch (view.getId()) {
                case R.id.overflowButton:
                    ActionMenu popupMenu = new ActionMenu(overflowButton, solve.isHistory() ? R.menu.menu_list_detail_history : R.menu.menu_list_detail, android.graphics.Color.WHITE);
                    popupMenu.setOnMenuItemClickListener(new androidx.appcompat.widget.PopupMenu.OnMenuItemClickListener() {
                        @Override
                        public boolean onMenuItemClick(MenuItem item) {
                            switch (item.getItemId()) {
                                case R.id.replay_scramble:
                                    if (solve.getScramble() != null && !solve.getScramble().trim().isEmpty()) {
                                        new com.aricneto.twistytimer.utils.TTIntent.BroadcastBuilder(
                                                com.aricneto.twistytimer.utils.TTIntent.CATEGORY_UI_INTERACTIONS,
                                                com.aricneto.twistytimer.utils.TTIntent.ACTION_GENERATE_SCRAMBLE)
                                                .puzzle(solve.getPuzzle(), solve.getSubtype())
                                                .scramble(solve.getScramble()).broadcast();
                                        dismiss();
                                    }
                                    return true;
                                case R.id.share:
                                    Intent shareIntent = new Intent();
                                    shareIntent.setAction(Intent.ACTION_SEND);
                                    String type = solve.getPuzzle();
                                    if (PuzzleUtils.TYPE_ALGORITHM_PRACTICE.equals(type)) {
                                        type = PracticeEvents.cubeType(type, solve.getSubtype());
                                    }
                                    String result = PuzzleUtils.TYPE_333_FMC.equals(solve.getPuzzle())
                                            ? moveCountLabel()
                                            : PuzzleUtils.convertTimeToString(solve.getTime(), PuzzleUtils.FORMAT_DEFAULT) + "s.";
                                    shareIntent.putExtra(Intent.EXTRA_TEXT, result + "\n" + solve.getComment() + "\n" + solve.getScramble()
                                            + (PuzzleUtils.isSupportedPuzzle(type) && !PracticeEvents.needsSetup(type)
                                            && !android.text.TextUtils.isEmpty(solve.getScramble())
                                            ? "\n" + com.aricneto.twistytimer.puzzle.ScrambleQueue.link(type, solve.getScramble()) : ""));
                                    shareIntent.setType("text/plain");
                                    getContext().startActivity(shareIntent);
                                    break;
                                case R.id.remove:
                                    dbHandler.deleteSolveByID(mId);
                                    updateList();
                                    break;
                                case R.id.history_to:
                                    solve.setHistory(true);
                                    Toast.makeText(getContext(), getString(R.string.sent_to_history), Toast.LENGTH_SHORT).show();
                                    dbHandler.updateSolve(solve);
                                    updateList();
                                    dismiss();
                                    break;
                                case R.id.history_from:
                                    solve.setHistory(false);
                                    Toast.makeText(getContext(), getString(R.string.sent_to_session), Toast.LENGTH_SHORT).show();
                                    dbHandler.updateSolve(solve);
                                    updateList();
                                    dismiss();
                                    break;
                            }
                            return true;
                        }
                    });
                    popupMenu.show();
                    break;
                case R.id.editButton:
                    if (PuzzleUtils.TYPE_333_FMC.equals(solve.getPuzzle())) {
                        editMoveCount();
                        break;
                    }
                    ThemeUtils.roundAndShowDialog(mContext, new TimerDialog(mContext)
                            .title(R.string.select_penalty)
                            .singleChoice(R.array.array_penalties, solve.getPenalty(), which -> {
                                switch (which) {
                                    default:
                                        solve = PuzzleUtils.applyPenalty(solve, which);
                                        break;
                                    case 0: // No penalty
                                        solve = PuzzleUtils.applyPenalty(solve, PuzzleUtils.NO_PENALTY);
                                        break;
                                    case 1: // +2
                                        solve = PuzzleUtils.applyPenalty(solve, PuzzleUtils.PENALTY_PLUSTWO);
                                        break;
                                    case 2: // DNF
                                        solve = PuzzleUtils.applyPenalty(solve, PuzzleUtils.PENALTY_DNF);
                                        break;
                                }
                                dbHandler.updateSolve(solve);
                                // dismiss dialog
                                updateList();
                            })
                            .negativeText(R.string.action_cancel));
                    break;
                case R.id.commentButton:
                    TimerDialog dialog = ThemeUtils.roundDialog(mContext, new TimerDialog(mContext)
                            .title(R.string.edit_comment)
                            .input("", solve.getComment(), (dialog1, input) -> {
                                solve.setComment(input.toString());
                                dbHandler.updateSolve(solve);
                                Toast.makeText(getContext(), getString(R.string.added_comment), Toast.LENGTH_SHORT).show();
                                updateList();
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
                case R.id.scrambleText:
                    AnimUtils.toggleContentVisibility(scrambleImage);
                    break;
            }
        }
    };
    private Context mContext;

    private String moveCountLabel() {
        if (solve.getPenalty() == PuzzleUtils.PENALTY_DNF) return "DNF";
        int moves = solve.getTime() / 1000;
        return getResources().getQuantityString(R.plurals.fmc_moves, moves, moves);
    }

    private void editMoveCount() {
        int moves = solve.getTime() / 1000;
        TimerDialog dialog = ThemeUtils.roundDialog(mContext, new TimerDialog(mContext)
                .title(R.string.edit_move_count)
                .input(getString(R.string.fmc_moves_label), moves > 0 ? String.valueOf(moves) : "",
                        false, (ignored, input) -> {})
                .inputType(InputType.TYPE_CLASS_NUMBER)
                .neutralText(R.string.fmc_mark_dnf)
                .onNeutral((d, which) -> {
                    solve.setPenalty(PuzzleUtils.PENALTY_DNF);
                    TwistyTimer.getDBHandler().updateSolve(solve);
                    updateList();
                }));
        dialog.show();
        var input = dialog.getInputEditText();
        dialog.getButton(TimerDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                solve.setTime(MoveCount.parse(input.getText().toString()));
            } catch (NumberFormatException invalid) {
                input.setError(getString(R.string.invalid_move_count));
                return;
            }
            solve.setPenalty(PuzzleUtils.NO_PENALTY);
            TwistyTimer.getDBHandler().updateSolve(solve);
            updateList();
            dialog.dismiss();
        });
    }

    public static TimeDialog newInstance(long id) {
        TimeDialog timeDialog = new TimeDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        timeDialog.setArguments(args);
        return timeDialog;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        requireDialog().requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = inflater.inflate(R.layout.dialog_time_details, container);
        //this.setEnterTransition(R.anim.activity_slide_in);
        this.timeText = dialogView.findViewById(R.id.timeText);
        this.penaltyText = dialogView.findViewById(R.id.puzzlePenaltyText);
        this.dateText = dialogView.findViewById(R.id.dateText);
        this.scrambleText = dialogView.findViewById(R.id.scrambleText);
        scrambleText.setOnLongClickListener(view -> {
            if (solve == null || !PuzzleUtils.TYPE_333.equals(solve.getPuzzle()) || solve.getScramble() == null
                    || solve.getScramble().length() > 300
                    || !solve.getScramble().matches("(?:[URFDLB][2']? +)*[URFDLB][2']?")) return false;
            final String saved = solve.getScramble();
            final Context context = requireContext();
            android.os.AsyncTask.THREAD_POOL_EXECUTOR.execute(() -> {
                String result = new com.aricneto.twistytimer.solver.RubiksCubeOptimalCross(
                        context.getString(R.string.optimal_cross)).getTip(saved);
                view.post(() -> {
                    if (isAdded()) ThemeUtils.roundAndShowDialog(context, new TimerDialog(context)
                            .title(R.string.optimal_cross).content(result).positiveText(android.R.string.ok));
                });
            });
            return true;
        });
        this.editButton = dialogView.findViewById(R.id.editButton);
        this.commentButton = dialogView.findViewById(R.id.commentButton);
        this.commentText = dialogView.findViewById(R.id.commentText);
        this.overflowButton = dialogView.findViewById(R.id.overflowButton);
        this.scrambleImage = dialogView.findViewById(R.id.scramble_image);
        mContext = getContext();

        mId = getArguments().getLong("id");

        //Log.d("TIME DIALOG", "mId: " + mId + "\nexists: " + handler.idExists(mId));

        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        //getDialog().getWindow().setWindowAnimations(R.style.DialogAnimationScale);

        final Solve matchedSolve = TwistyTimer.getDBHandler().getSolve(mId);

        if (matchedSolve != null) {
            solve = matchedSolve;

            boolean fmc = PuzzleUtils.TYPE_333_FMC.equals(solve.getPuzzle());
            timeText.setText(fmc ? moveCountLabel()
                    : Html.fromHtml(PuzzleUtils.convertTimeToString(solve.getTime(), PuzzleUtils.FORMAT_SMALL_MILLI)));
            if (fmc) {
                editButton.setContentDescription(getText(R.string.edit_move_count));
                androidx.appcompat.widget.TooltipCompat.setTooltipText(editButton, getText(R.string.edit_move_count));
            }
            dateText.setText(new DateTime(solve.getDate()).toString("d MMM y'\n'H':'mm"));

            int cubes = PracticeEvents.count(solve.getPuzzle(), solve.getSubtype());
            boolean multi = cubes > 1 && !android.text.TextUtils.isEmpty(solve.getScramble());
            if (multi) {
                scrambleText.setText(getString(R.string.multi_open, solve.getScramble().split("\\n").length));
                scrambleText.setOnClickListener(v -> {
                    BottomSheetDetailDialog sheet = BottomSheetDetailDialog.newInstance();
                    sheet.setDetailText(solve.getScramble());
                    sheet.setCubeCount(cubes);
                    sheet.show(getChildFragmentManager(), "saved_cubes");
                });
                scrambleImage.setVisibility(View.GONE);
            } else {
                scrambleText.setText(solve.getScramble());
                scrambleText.setOnClickListener(clickListener);
            }

            if (fmc)
                penaltyText.setVisibility(View.GONE);
            else if (solve.getPenalty() == PuzzleUtils.PENALTY_DNF)
                penaltyText.setText("DNF");
            else if (PuzzleUtils.penaltySeconds(solve.getPenalty()) > 0)
                penaltyText.setText("+" + PuzzleUtils.penaltySeconds(solve.getPenalty()));
            else
                penaltyText.setVisibility(View.GONE);

            if (solve.getComment() != null) {
                if (! solve.getComment().equals("")) {
                    commentText.setText(solve.getComment());
                    commentText.setVisibility(View.VISIBLE);
                }
            }

            if (android.text.TextUtils.isEmpty(solve.getScramble())) {
                scrambleText.setVisibility(View.GONE);
            }

            overflowButton.setOnClickListener(clickListener);
            editButton.setOnClickListener(clickListener);
            commentButton.setOnClickListener(clickListener);

        }

        return dialogView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (solve == null) {
            dismiss();
        } else if (PracticeEvents.count(solve.getPuzzle(), solve.getSubtype()) == 1
                && !android.text.TextUtils.isEmpty(solve.getScramble())) {
            new GenerateScrambleImage().execute();
        }
    }

    public void setDialogListener(DialogListener listener) {
        dialogListener = listener;
    }

    private void updateList() {
        if (dialogListener != null) {
            dialogListener.onUpdateDialog();
        } else {
            TTIntent.broadcast(TTIntent.CATEGORY_TIME_DATA_CHANGES, TTIntent.ACTION_TIMES_MODIFIED);
        }
        dismiss();
    }

    @Override
    public void onDestroyView() {
        timeText = null;
        penaltyText = null;
        dateText = null;
        scrambleText = null;
        editButton = null;
        commentButton = null;
        commentText = null;
        overflowButton = null;
        scrambleImage = null;
        if (dialogListener != null)
            dialogListener.onDismissDialog();
        super.onDestroyView();
    }

    private class GenerateScrambleImage extends AsyncTask<Void, Void, Drawable> {

        @Override
        protected Drawable doInBackground(Void... voids) {
            ScrambleGenerator generator = new ScrambleGenerator(solve.getPuzzle(), solve.getSubtype());
            return generator.generateImageFromScramble(
                    PreferenceManager.getDefaultSharedPreferences(TwistyTimer.getAppContext()),
                    solve.getScramble());
        }

        @Override
        protected void onPostExecute(Drawable drawable) {
            super.onPostExecute(drawable);
            if (scrambleImage != null)
                scrambleImage.setImageDrawable(drawable);
        }
    }

}
