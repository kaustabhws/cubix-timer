package com.aricneto.twistytimer.fragment.dialog;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.aricneto.twistify.R;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

public class BottomSheetDetailDialog extends SynchronizedRecessedSheet {

    TextView detailTextView;
    TextView hintTextView;
    View hintDividerView;
    View hintTitleView;
    View hintProgress;

    private boolean hasHints = false;

    private String detailText;
    private String hintText;
    private float detailTextSize = 1f;
    private int cubeCount = 1;

    public void setCubeCount(int count) {
        cubeCount = count;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("detail", detailText);
        state.putFloat("textScale", detailTextSize);
        state.putInt("cubeCount", cubeCount);
    }

    public static BottomSheetDetailDialog newInstance() {
        return new BottomSheetDetailDialog();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_bottomsheet_detail, container, false);
        this.detailTextView = view.findViewById(R.id.detail_text);
        this.hintTextView = view.findViewById(R.id.hint_text);
        this.hintDividerView = view.findViewById(R.id.hint_divider);
        this.hintTitleView = view.findViewById(R.id.hint_title);
        this.hintProgress = view.findViewById(R.id.hint_progress);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            detailText = savedInstanceState.getString("detail", detailText);
            detailTextSize = savedInstanceState.getFloat("textScale", detailTextSize);
            cubeCount = savedInstanceState.getInt("cubeCount", cubeCount);
        }
        if (cubeCount > 1 && detailText != null) {
            android.widget.LinearLayout rows = view.findViewById(R.id.multi_scrambles);
            rows.setVisibility(View.VISIBLE);
            detailTextView.setVisibility(View.GONE);
            String[] moves = detailText.split("\\n");
            for (int i = 0; i < moves.length; i++) {
                View row = getLayoutInflater().inflate(R.layout.item_multi_scramble, rows, false);
                TextView label = row.findViewById(R.id.cube_number);
                label.setText(getString(R.string.multi_cube_label, i + 1, moves.length));
                TextView algorithm = row.findViewById(R.id.cube_moves);
                algorithm.setText(moves[i].trim());
                algorithm.setTextSize(TypedValue.COMPLEX_UNIT_PX, algorithm.getTextSize() * detailTextSize);
                rows.addView(row);
            }
        } else {
            detailTextView.setText(detailText);
        }
        detailTextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, detailTextView.getTextSize() * detailTextSize);

        if (!hasHints) {
            setHintVisibility(999);
        } else {
            setHintVisibility(View.GONE);
        }
    }

    public void setDetailText(String text) {
        detailText = text;
    }

    public void setHintText(String text) {
        hintText = text;
        if (hintTextView != null) {
            hintTextView.setText(hintText);
        }
    }

    public void setDetailTextSize (float size) {
        this.detailTextSize = size;
    }

    public void hasHints(boolean hasHints) {
        this.hasHints = hasHints;
    }

    public void setHintVisibility(int visibility) {
        if (hintTextView != null) {
            if (visibility == View.VISIBLE) {
                hintTextView.setVisibility(View.VISIBLE);
                hintProgress.setVisibility(View.GONE);
                hintTitleView.setVisibility(View.VISIBLE);
                hintDividerView.setVisibility(View.VISIBLE);
            } else if (visibility == View.GONE) {
                hintTextView.setVisibility(View.GONE);
                hintProgress.setVisibility(View.VISIBLE);
                hintTitleView.setVisibility(View.VISIBLE);
                hintDividerView.setVisibility(View.VISIBLE);
            } else {
                hintProgress.setVisibility(View.GONE);
                hintTextView.setVisibility(View.GONE);
                hintTitleView.setVisibility(View.GONE);
                hintDividerView.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        detailTextView = null;
        hintTextView = null;
        hintDividerView = null;
        hintTitleView = null;
        hintProgress = null;
    }

}
