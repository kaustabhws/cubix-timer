package com.aricneto.twistytimer.fragment.dialog;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import androidx.fragment.app.DialogFragment;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.activity.MainActivity;
import com.aricneto.twistytimer.utils.ThemeUtils;


/**
 * Created by Ari on 09/02/2016.
 */
public class SchemeSelectDialogMain extends DialogFragment {

    private Context mContext;

    View top;
    View left;
    View front;
    View right;
    View back;
    View down;
    TextView reset;
    TextView done;

    public static SchemeSelectDialogMain newInstance() {
        return new SchemeSelectDialogMain();
    }

    private View.OnClickListener clickListener = new View.OnClickListener() {
        @Override
        public void onClick(final View view) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(TwistyTimer.getAppContext());
            final SharedPreferences.Editor editor = sp.edit();
            String currentHex = "FFFFFF";
            switch (view.getId()) {
                case R.id.top:
                    currentHex = sp.getString("cubeTop", "FFFFFF");
                    break;
                case R.id.left:
                    currentHex = sp.getString("cubeLeft", "FF8B24");
                    break;
                case R.id.front:
                    currentHex = sp.getString("cubeFront", "02D040");
                    break;
                case R.id.right:
                    currentHex = sp.getString("cubeRight", "EC0000");
                    break;
                case R.id.back:
                    currentHex = sp.getString("cubeBack", "304FFE");
                    break;
                case R.id.down:
                    currentHex = sp.getString("cubeDown", "FDD835");
                    break;
            }

            ColorPickerDialog.show(requireContext(), Color.parseColor("#" + currentHex), color -> {
                String hexColor = String.format(java.util.Locale.ROOT, "%06X", color & 0xFFFFFF);
                setColor(view, color);
                switch (view.getId()) {
                    case R.id.top: editor.putString("cubeTop", hexColor); break;
                    case R.id.left: editor.putString("cubeLeft", hexColor); break;
                    case R.id.front: editor.putString("cubeFront", hexColor); break;
                    case R.id.right: editor.putString("cubeRight", hexColor); break;
                    case R.id.back: editor.putString("cubeBack", hexColor); break;
                    case R.id.down: editor.putString("cubeDown", hexColor); break;
                }
                editor.apply();
            });
        }
    };

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        requireDialog().requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = inflater.inflate(R.layout.dialog_scheme_select_main, container);
        this.top = dialogView.findViewById(R.id.top);
        this.left = dialogView.findViewById(R.id.left);
        this.front = dialogView.findViewById(R.id.front);
        this.right = dialogView.findViewById(R.id.right);
        this.back = dialogView.findViewById(R.id.back);
        this.down = dialogView.findViewById(R.id.down);
        this.reset = dialogView.findViewById(R.id.reset);
        this.done = dialogView.findViewById(R.id.done);

        mContext = getContext();

        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        final SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(TwistyTimer.getAppContext());

        setColor(top, Color.parseColor("#" + sp.getString("cubeTop", "FFFFFF")));
        setColor(left, Color.parseColor("#" + sp.getString("cubeLeft", "FF8B24")));
        setColor(front, Color.parseColor("#" + sp.getString("cubeFront", "02D040")));
        setColor(right, Color.parseColor("#" + sp.getString("cubeRight", "EC0000")));
        setColor(back, Color.parseColor("#" + sp.getString("cubeBack", "304FFE")));
        setColor(down, Color.parseColor("#" + sp.getString("cubeDown", "FDD835")));

        top.setOnClickListener(clickListener);
        left.setOnClickListener(clickListener);
        front.setOnClickListener(clickListener);
        right.setOnClickListener(clickListener);
        back.setOnClickListener(clickListener);
        down.setOnClickListener(clickListener);

        reset.setOnClickListener(view -> ThemeUtils.roundAndShowDialog(mContext, new TimerDialog(mContext)
                .content(R.string.reset_colorscheme)
                .positiveText(R.string.action_reset_colorscheme)
                .negativeText(R.string.action_cancel)
                .onPositive((dialog, which) -> {
                    SharedPreferences.Editor editor = sp.edit();
                    editor.putString("cubeTop", "FFFFFF");
                    editor.putString("cubeLeft", "EF6C00");
                    editor.putString("cubeFront", "02D040");
                    editor.putString("cubeRight", "EC0000");
                    editor.putString("cubeBack", "304FFE");
                    editor.putString("cubeDown", "FDD835");
                    editor.apply();
                    setColor(top, Color.parseColor("#FFFFFF"));
                    setColor(left, Color.parseColor("#EF6C00"));
                    setColor(front, Color.parseColor("#02D040"));
                    setColor(right, Color.parseColor("#EC0000"));
                    setColor(back, Color.parseColor("#304FFE"));
                    setColor(down, Color.parseColor("#FDD835"));
                })));

        done.setOnClickListener(view -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).onRecreateRequired();
            }
            dismiss();
        });

        return dialogView;
    }

    private void setColor(View view, int color) {
        Drawable drawable = ContextCompat.getDrawable(getContext(), R.drawable.square);
        Drawable wrap = DrawableCompat.wrap(drawable);
        DrawableCompat.setTint(wrap, color);
        DrawableCompat.setTintMode(wrap, PorterDuff.Mode.MULTIPLY);
        wrap = wrap.mutate();
        view.setBackground(wrap);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        top = null;
        left = null;
        front = null;
        right = null;
        back = null;
        down = null;
        reset = null;
        done = null;
    }
}
