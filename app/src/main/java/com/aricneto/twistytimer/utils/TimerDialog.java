package com.aricneto.twistytimer.utils;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatEditText;

/** Shared AppCompat dialogs for confirmations, text entry and solve transfers. */
public final class TimerDialog extends AlertDialog {
    public interface SingleButtonCallback {
        void onClick(TimerDialog dialog, int button);
    }

    public interface InputCallback {
        void accept(TimerDialog dialog, CharSequence value);
    }

    public interface Selection {
        void select(int position);
    }

    private EditText input;
    private Integer pendingInputType;
    private View custom;
    private ProgressBar progress;
    private int minLength;
    private int maxLength = Integer.MAX_VALUE;
    private int negativeColor;
    private int neutralColor;
    private SingleButtonCallback positive;
    private SingleButtonCallback neutral;
    private SingleButtonCallback any;

    public TimerDialog(Context context) {
        super(context);
    }

    @Override
    protected void onStart() {
        super.onStart();
        DialogDepth.attach(this);
    }

    public TimerDialog title(int resource) {
        setTitle(resource);
        return this;
    }

    public TimerDialog content(int resource) {
        return content(getContext().getText(resource));
    }

    public TimerDialog content(CharSequence text) {
        setMessage(text);
        return this;
    }

    public TimerDialog customView(View view) {
        custom = view;
        setView(view);
        return this;
    }

    public View getCustomView() {
        return custom;
    }

    public TimerDialog cancelable(boolean enabled) {
        setCancelable(enabled);
        return this;
    }

    public TimerDialog positiveText(int resource) {
        setActionButton(BUTTON_POSITIVE, resource);
        return this;
    }

    public TimerDialog negativeText(int resource) {
        setActionButton(BUTTON_NEGATIVE, resource);
        return this;
    }

    public TimerDialog neutralText(int resource) {
        setActionButton(BUTTON_NEUTRAL, resource);
        return this;
    }

    public TimerDialog negativeColor(int color) {
        negativeColor = color;
        return this;
    }

    public TimerDialog neutralColor(int color) {
        neutralColor = color;
        return this;
    }

    public TimerDialog onPositive(SingleButtonCallback callback) {
        positive = callback;
        return this;
    }

    public TimerDialog onNeutral(SingleButtonCallback callback) {
        neutral = callback;
        return this;
    }

    public TimerDialog onAny(SingleButtonCallback callback) {
        any = callback;
        return this;
    }

    private void dispatch(int button) {
        if (button == BUTTON_POSITIVE && positive != null) positive.onClick(this, button);
        if (button == BUTTON_NEUTRAL && neutral != null) neutral.onClick(this, button);
        if (any != null) any.onClick(this, button);
    }

    public void setActionButton(int button, int label) {
        CharSequence text = getContext().getText(label);
        if (isShowing()) {
            Button action = getButton(button);
            action.setText(text);
            action.setVisibility(View.VISIBLE);
            action.setOnClickListener(view -> {
                dispatch(button);
                dismiss();
            });
        } else {
            setButton(button, text, (dialog, which) -> dispatch(which));
        }
    }

    public TimerDialog input(String hint, String initial, InputCallback callback) {
        return input(hint, initial, true, callback);
    }

    public TimerDialog input(String hint, String initial, boolean allowEmpty, InputCallback callback) {
        input = new AppCompatEditText(getContext());
        if (pendingInputType != null) input.setInputType(pendingInputType);
        input.setHint(hint);
        input.setText(initial);
        input.setSelection(input.length());
        if (!allowEmpty) minLength = Math.max(1, minLength);
        int padding = Math.round(24 * getContext().getResources().getDisplayMetrics().density);
        setView(input, padding, 0, padding, 0);
        positiveText(android.R.string.ok);
        negativeText(android.R.string.cancel);
        return onPositive((dialog, which) -> callback.accept(dialog, input.getText()));
    }

    public TimerDialog inputRange(int min, int max) {
        minLength = min;
        maxLength = max;
        return this;
    }

    public TimerDialog inputType(int type) {
        pendingInputType = (type & android.text.InputType.TYPE_MASK_CLASS) == 0
                ? type | android.text.InputType.TYPE_CLASS_TEXT : type;
        if (input != null) input.setInputType(pendingInputType);
        return this;
    }

    public EditText getInputEditText() {
        return input;
    }

    public TimerDialog singleChoice(int entries, int checked, Selection callback) {
        android.widget.ListView list = new android.widget.ListView(getContext());
        list.setChoiceMode(android.widget.ListView.CHOICE_MODE_SINGLE);
        list.setAdapter(android.widget.ArrayAdapter.createFromResource(getContext(), entries,
                android.R.layout.simple_list_item_single_choice));
        list.setItemChecked(checked, true);
        list.setOnItemClickListener((parent, view, position, id) -> {
            callback.select(position);
            dismiss();
        });
        return customView(list);
    }

    public TimerDialog progress() {
        progress = new ProgressBar(getContext(), null, android.R.attr.progressBarStyleHorizontal);
        positiveText(android.R.string.ok);
        neutralText(android.R.string.ok);
        return customView(progress);
    }

    public void setMaxProgress(int max) {
        progress.setMax(max);
    }

    public void setProgress(int value) {
        progress.setProgress(value);
    }

    public void setContent(int resource) {
        setContent(getContext().getText(resource));
    }

    public void setContent(CharSequence message) {
        progress.setVisibility(View.GONE);
        setMessage(message);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (progress != null) {
            getButton(BUTTON_POSITIVE).setVisibility(View.GONE);
            getButton(BUTTON_NEUTRAL).setVisibility(View.GONE);
        }
        if (negativeColor != 0) getButton(BUTTON_NEGATIVE).setTextColor(negativeColor);
        if (neutralColor != 0) getButton(BUTTON_NEUTRAL).setTextColor(neutralColor);
        if (input == null) return;

        if (maxLength < Integer.MAX_VALUE) {
            input.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(maxLength) });
        }
        Button save = getButton(BUTTON_POSITIVE);
        save.setEnabled(input.length() >= minLength);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                save.setEnabled(s.length() >= minLength && s.length() <= maxLength);
            }
        });
    }
}
