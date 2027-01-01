package com.aricneto.twistytimer.activity;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import androidx.appcompat.widget.AppCompatTextView;
import android.view.View;

import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.LocaleUtils;
import com.aricneto.twistytimer.utils.StoreUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;

import de.psdev.licensesdialog.LicensesDialog;

public class AboutActivity extends TimerActivity {

    AppCompatTextView licenseButton;
    AppCompatTextView sourceButton;
    android.widget.TextView appVersion;
    AppCompatTextView translatorsButton;
    View backButton;

    View.OnClickListener clickListener = new View.OnClickListener() {
        @Override
        public void onClick(View view) {
            switch (view.getId()) {
                case R.id.licenseButton:
                    new LicensesDialog.Builder(AboutActivity.this)
                        .setNotices(R.raw.notices_app)
                        .build()
                        .show();
                    break;
                case R.id.translatorsButton:
                    ThemeUtils.roundAndShowDialog(AboutActivity.this, new TimerDialog(AboutActivity.this)
                        .title(R.string.upstream_translations)
                        .content(StoreUtils.getStringFromRaw(getResources(), R.raw.translators))
                        .positiveText(R.string.action_ok));
                    break;
                case R.id.sourceButton:
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/kaustabhws/cubix-timer"));
                    startActivity(browserIntent);
                    break;
            }
        }
    };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleUtils.updateLocale(newBase));
    }

    @Override
    protected boolean usesLightSystemBars() {
        int background = ThemeUtils.fetchAttrColor(this, R.attr.colorPrimary);
        return androidx.core.graphics.ColorUtils.calculateLuminance(background) > 0.179;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(ThemeUtils.getPreferredTheme());

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        // TimerActivity pads this container around the scroll view for both system bars.
        findViewById(android.R.id.content).setBackgroundColor(
                ThemeUtils.fetchAttrColor(this, R.attr.colorPrimary));
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        this.licenseButton = findViewById(R.id.licenseButton);
        this.sourceButton = findViewById(R.id.sourceButton);
        this.appVersion = findViewById(R.id.appVersion);
        this.translatorsButton = findViewById(R.id.translatorsButton);
        this.backButton = findViewById(R.id.back);

        backButton.setOnClickListener(v -> onBackPressed());

        try {
            String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            appVersion.setText(versionName);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        licenseButton.setOnClickListener(clickListener);
        sourceButton.setOnClickListener(clickListener);
        findViewById(R.id.feedbackButton).setOnClickListener(v -> startActivity(new Intent(
                Intent.ACTION_VIEW, Uri.parse("https://github.com/kaustabhws/cubix-timer/issues"))));
        findViewById(R.id.upstreamButton).setOnClickListener(v -> startActivity(new Intent(
                Intent.ACTION_VIEW, Uri.parse("https://github.com/aricneto/TwistyTimer/graphs/contributors"))));
        translatorsButton.setOnClickListener(clickListener);
    }
}
