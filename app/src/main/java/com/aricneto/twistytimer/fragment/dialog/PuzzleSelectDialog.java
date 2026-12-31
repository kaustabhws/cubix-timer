package com.aricneto.twistytimer.fragment.dialog;

import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.listener.DialogListenerMessage;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.puzzle.PracticeEvents;

import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class PuzzleSelectDialog extends DialogFragment {

    private DialogListenerMessage dialogListener;

    public static PuzzleSelectDialog newInstance() {
        return new PuzzleSelectDialog();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        requireDialog().requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = inflater.inflate(R.layout.dialog_puzzle_select, container);
        RecyclerView puzzleRecycler = dialogView.findViewById(R.id.list);

        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));


        GridLayoutManager layoutManager = new GridLayoutManager(requireContext(), 3, RecyclerView.VERTICAL, false);
        puzzleRecycler.setLayoutManager(layoutManager);

        puzzleRecycler.setAdapter(new PuzzleSelectAdapter(type -> {
            if (dialogListener != null) PracticeEvents.open(requireContext(), type, dialogListener);
        }));

        return dialogView;
    }

    @Override
    public void onStart() {
        super.onStart();
        Resources resources = getResources();
        int widthDp = Math.min(306, resources.getConfiguration().screenWidthDp - 32);
        int widthPx = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                widthDp, resources.getDisplayMetrics()));
        requireDialog().getWindow().setLayout(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public void setDialogListener(DialogListenerMessage listener) {
        this.dialogListener = listener;
    }
}

class PuzzleSelectAdapter extends RecyclerView.Adapter<PuzzleSelectAdapter.CardViewHolder> {

    private final List<String> puzzles = PuzzleUtils.PUZZLE_TYPES.stream()
            .filter(type -> !PuzzleUtils.TYPE_ALGORITHM_PRACTICE.equals(type))
            .collect(java.util.stream.Collectors.toList());
    private final DialogListenerMessage dialogListener;

    PuzzleSelectAdapter(DialogListenerMessage listener) {
        this.dialogListener = listener;
    }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final ImageView icon;

        public CardViewHolder(View view) {
            super(view);
            this.title = view.findViewById(R.id.title);
            this.icon = view.findViewById(R.id.icon);
        }
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_puzzle_select, parent, false);
        CardViewHolder viewHolder = new CardViewHolder(view);

        return viewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        String type = puzzles.get(position);
        int fullName = PuzzleUtils.getPuzzleNameFromType(type);
        int accessibilityName = switch (type) {
            case PuzzleUtils.TYPE_333_OH -> R.string.cube_333_oh;
            case PuzzleUtils.TYPE_333_BLD -> R.string.blind_333;
            case PuzzleUtils.TYPE_444_BLD -> R.string.blind_444;
            case PuzzleUtils.TYPE_555_BLD -> R.string.blind_555;
            case PuzzleUtils.TYPE_MULTI_BLD -> R.string.cube_333_multi_blind;
            case PuzzleUtils.TYPE_333_FMC -> R.string.fmc_accessibility_label;
            default -> fullName;
        };
        holder.itemView.setContentDescription(holder.itemView.getContext().getText(accessibilityName));
        holder.title.setText(fullName);
        holder.icon.setImageResource(switch (type) {
            case PuzzleUtils.TYPE_222 -> R.drawable.ic_2x2;
            case PuzzleUtils.TYPE_333 -> R.drawable.ic_3x3;
            case PuzzleUtils.TYPE_444 -> R.drawable.ic_4x4;
            case PuzzleUtils.TYPE_555 -> R.drawable.ic_5x5;
            case PuzzleUtils.TYPE_666 -> R.drawable.ic_6x6;
            case PuzzleUtils.TYPE_777 -> R.drawable.ic_7x7;
            case PuzzleUtils.TYPE_SKEWB -> R.drawable.ic_skewb;
            case PuzzleUtils.TYPE_MEGA -> R.drawable.ic_mega;
            case PuzzleUtils.TYPE_PYRA -> R.drawable.ic_pyra;
            case PuzzleUtils.TYPE_SQUARE1 -> R.drawable.ic_sq1;
            case PuzzleUtils.TYPE_CLOCK -> R.drawable.ic_clock;
            case PuzzleUtils.TYPE_FTO -> R.drawable.ic_fto;
            case PuzzleUtils.TYPE_333_BLD -> R.drawable.ic_puzzle_333_bld;
            case PuzzleUtils.TYPE_444_BLD -> R.drawable.ic_puzzle_444_bld;
            case PuzzleUtils.TYPE_555_BLD -> R.drawable.ic_puzzle_555_bld;
            case PuzzleUtils.TYPE_MULTI_BLD -> R.drawable.ic_puzzle_multi_blind;
            case PuzzleUtils.TYPE_333_OH -> R.drawable.ic_puzzle_one_handed;
            case PuzzleUtils.TYPE_333_FMC -> R.drawable.ic_puzzle_fmc;
            case PuzzleUtils.TYPE_CUSTOM -> R.drawable.ic_category_add;
            default -> throw new IllegalArgumentException("Unknown puzzle " + type);
        });
        holder.itemView.setOnClickListener(v -> dialogListener.onUpdateDialog(type));
    }

    @Override
    public int getItemCount() {
        return puzzles.size();
    }
}
