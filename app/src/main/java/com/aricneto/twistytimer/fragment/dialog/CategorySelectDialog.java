package com.aricneto.twistytimer.fragment.dialog;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ListView;

import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.adapter.BottomSheetSpinnerAdapter;
import com.aricneto.twistytimer.database.DatabaseHandler;
import com.aricneto.twistytimer.fragment.TimerFragment;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.listener.DialogListenerMessage;
import com.aricneto.twistytimer.puzzle.TrainerScrambler;
import com.aricneto.twistytimer.puzzle.PracticeEvents;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;

import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.aricneto.twistytimer.layout.ActionMenu;
import androidx.fragment.app.DialogFragment;

public class CategorySelectDialog extends DialogFragment {

    private static final String KEY_SAVEDSUBTYPE = "savedSubtype";

    View addCategoryButton;
    ListView listView;

    // Puzzle and subtypes that are currently selected
    private String                         currentPuzzle;
    private String                         currentSubtype;
    private String                         currentTimerMode;
    private TrainerScrambler.TrainerSubset currentSubset;
    private List<String>                   subtypeList;

    // Subtype that's currently being edited
    private String currentEditSubtype = "";


    private DialogListenerMessage dialogListenerMessage;

    private BottomSheetSpinnerAdapter mAdapter;
    private AdapterView.OnItemClickListener mItemClickListener;
    private AdapterView.OnItemLongClickListener mItemLongClickListener;
    private View.OnClickListener mOnClickListener;
    private Context mContext;

    public static CategorySelectDialog newInstance(String currentPuzzle, String currentPuzzleSubtype, String currentTimerMode, TrainerScrambler.TrainerSubset currentSubset) {
        CategorySelectDialog dialog = new CategorySelectDialog();
        Bundle args = new Bundle();
        args.putString("puzzle", currentPuzzle);
        args.putString("subtype", currentPuzzleSubtype);
        args.putString("mode", currentTimerMode);
        args.putSerializable("subset", currentSubset);
        dialog.setArguments(args);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        requireDialog().requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = inflater.inflate(R.layout.dialog_category_select, container, false);
        this.addCategoryButton = view.findViewById(R.id.add_category);
        this.listView = view.findViewById(R.id.list);
        mContext = getContext();

        return view;
    }

    @SuppressWarnings("RestrictedApi")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // retrieve arguments
        currentPuzzle = getArguments().getString("puzzle");
        currentSubtype = getArguments().getString("subtype");
        currentTimerMode = getArguments().getString("mode");
        currentSubset = (TrainerScrambler.TrainerSubset) getArguments().getSerializable("subset");

        DatabaseHandler dbHandler = TwistyTimer.getDBHandler();
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(getContext());
        SharedPreferences.Editor editor = sharedPreferences.edit();

        // get a list of all subtypes
        subtypeList = dbHandler.getAllSubtypesFromType(currentPuzzle);

        if (subtypeList.isEmpty() && !PracticeEvents.needsSetup(currentPuzzle)) {
            // if subtype list is empty, create a new entry
            dbHandler.addSolve(new Solve(1, currentPuzzle, "Normal", 0L, "", PuzzleUtils.PENALTY_HIDETIME, "", true));
        } else if (subtypeList.size() == 1) {
            currentSubtype = subtypeList.get(0);
        }

        updateList(dbHandler);

        // Create subtype
        TimerDialog createSubtypeDialog = ThemeUtils.roundDialog(mContext, new TimerDialog(mContext)
                .title(R.string.enter_type_name)
                .inputRange(2, 32)
                .input(mContext.getString(R.string.enter_type_name), "", false, (materialDialog, input) -> {
                    // add a single hidden solve with that category name to save it
                    dbHandler.addSolve(new Solve(1, currentPuzzle, input.toString(), 0L, "", PuzzleUtils.PENALTY_HIDETIME, "", true));
                    currentSubtype = input.toString();
                    updateList(dbHandler);

                    editor.putString(KEY_SAVEDSUBTYPE + currentPuzzle, currentSubtype);
                    editor.apply();
                    if (dialogListenerMessage != null)
                        dialogListenerMessage.onUpdateDialog(currentSubtype);
                }));

        Context context = getContext();

        // click listeners
        // select a subtype
        listView.setOnItemClickListener((parent, view1, position, id) -> {
            // A subtype was selected
            currentSubtype = subtypeList.get(position);

            editor.putString(KEY_SAVEDSUBTYPE + currentPuzzle, currentSubtype);
            editor.apply();
            dialogListenerMessage.onUpdateDialog(currentSubtype);
            dismiss();
        });

        listView.setOnItemLongClickListener((parent, view12, position, id) -> {
            // Create a popup menu for each entry
            boolean fixedCategories = PuzzleUtils.TYPE_MULTI_BLD.equals(currentPuzzle)
                    || PuzzleUtils.TYPE_ALGORITHM_PRACTICE.equals(currentPuzzle);
            ActionMenu popupMenu = new ActionMenu(view12, fixedCategories ? R.menu.menu_category_remove
                    : R.menu.menu_category_options, Color.WHITE);
            popupMenu.setOnMenuItemClickListener(item -> {
                    switch (item.getItemId()) {
                        case R.id.rename:
                            currentEditSubtype = subtypeList.get(position);
                            //Rename subtype
                            ThemeUtils.roundAndShowDialog(mContext, new TimerDialog(mContext)
                                    .title(R.string.enter_new_name_dialog)
                                    .input("", "", false, (dialog, input) -> {
                                        String name = input.toString().trim();
                                        if (name.isEmpty()) return;
                                        currentSubtype = PuzzleUtils.TYPE_CUSTOM.equals(currentPuzzle)
                                                ? PracticeEvents.customCategory(name) : name;
                                        dbHandler.renameSubtype(currentPuzzle, currentEditSubtype, currentSubtype);
                                        updateList(dbHandler);

                                        editor.putString(KEY_SAVEDSUBTYPE + currentPuzzle, currentSubtype);
                                        if (currentTimerMode.equals(TimerFragment.TIMER_MODE_TRAINER))
                                            TrainerScrambler.renameCategory(currentSubset, currentEditSubtype, currentSubtype);
                                        editor.apply();
                                        dialogListenerMessage.onUpdateDialog(currentSubtype);
                                    })
                                    .inputRange(2, 32)
                                    .positiveText(R.string.action_done)
                                    .negativeText(R.string.action_cancel));
                            break;
                        case R.id.remove:
                            currentEditSubtype = subtypeList.get(position);
                            // Remove Subtype dialog
                            ThemeUtils.roundAndShowDialog(mContext, new TimerDialog(mContext)
                                    .title(R.string.remove_subtype_confirmation)
                                    .content(getString(R.string.remove_subtype_confirmation_content) + " \"" + PracticeEvents.categoryLabel(mContext, currentPuzzle, currentEditSubtype) + "\"?\n" + getString(R.string.remove_subtype_confirmation_content_continuation))
                                    .positiveText(R.string.action_remove)
                                    .negativeText(R.string.action_cancel)
                                    .onPositive((dialog, which) -> {
                                        dbHandler.deleteSubtype(currentPuzzle, currentEditSubtype);
                                        // After removing, change current subtype to first of list, if none exist, create "Normal" subtype
                                        if (subtypeList.size() > 1) {
                                            currentSubtype = dbHandler.getAllSubtypesFromType(currentPuzzle).get(0);
                                        } else {
                                            currentSubtype = "Normal";
                                        }
                                        updateList(dbHandler);

                                        editor.putString(KEY_SAVEDSUBTYPE + currentPuzzle, currentSubtype);
                                        editor.apply();
                                        dialogListenerMessage.onUpdateDialog(currentSubtype);
                                    }));
                            break;
                    }
                    return false;
            });

            popupMenu.show();
            return true;
        });
        addCategoryButton.setOnClickListener(v -> {
            if (PracticeEvents.needsSetup(currentPuzzle)) {
                PracticeEvents.configure(mContext, currentPuzzle, type -> {
                    String category = Prefs.getPrefs().getString(KEY_SAVEDSUBTYPE + type, currentSubtype);
                    dialogListenerMessage.onUpdateDialog(category);
                    dismiss();
                });
            } else {
                createSubtypeDialog.show();
            }
        });
    }

    private void updateList(DatabaseHandler dbHandler) {
        subtypeList = dbHandler.getAllSubtypesFromType(currentPuzzle);
        int[] icons = {};
        String[] labels = subtypeList.stream()
                .map(category -> PracticeEvents.categoryLabel(mContext, currentPuzzle, category))
                .toArray(String[]::new);
        mAdapter = new BottomSheetSpinnerAdapter(getContext(), labels, icons);
        listView.setAdapter(mAdapter);
    }

    public void setDialogListener(DialogListenerMessage dialogListener) {
        this.dialogListenerMessage = dialogListener;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        addCategoryButton = null;
        listView = null;
    }
}
