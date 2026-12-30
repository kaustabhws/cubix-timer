package com.aricneto.twistytimer.activity;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.aricneto.twistytimer.fragment.dialog.SynchronizedRecessedSheet;
import com.aricneto.twistytimer.utils.DialogDepth;
import com.aricneto.twistytimer.utils.IconTooltips;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.ThemeUtils;

/** Shared system bar and Back handling for the legacy full-screen layouts. */
abstract class TimerActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentStarted(FragmentManager manager, Fragment fragment) {
                        if (fragment instanceof DialogFragment modal
                                && !(fragment instanceof SynchronizedRecessedSheet)
                                && modal.getDialog() != null) {
                            DialogDepth.attach(modal.getDialog());
                        }
                    }
                }, true);
        WindowCompat.enableEdgeToEdge(getWindow());
        boolean light = usesLightSystemBars();
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(light);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(light);
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                    new FragmentManager.FragmentLifecycleCallbacks() {
                        @Override
                        public void onFragmentViewCreated(FragmentManager manager, Fragment fragment,
                                                          View view, Bundle state) {
                            IconTooltips.install(view);
                        }
                    }, true);
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!handleBack()) {
                    setEnabled(false);
                    try {
                        getOnBackPressedDispatcher().onBackPressed();
                    } finally {
                        setEnabled(true);
                    }
                }
            }
        });
    }

    protected boolean usesLightSystemBars() {
        return ThemeUtils.fetchAttrBool(this, ThemeUtils.getPreferredTheme(), R.styleable.BaseTwistyTheme_isLightTheme);
    }

    protected boolean handleBack() {
        return false;
    }

    @Override
    public void setContentView(int layout) {
        super.setContentView(layout);
        View content = findViewById(android.R.id.content);
        IconTooltips.install(content);
        View drawer = layout == R.layout.activity_main ? findViewById(R.id.navigation) : null;
        View insetContent = drawer == null ? content : findViewById(R.id.main_activity_container);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            insetContent.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard.bottom));
            if (drawer != null) drawer.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(content);
    }
}
