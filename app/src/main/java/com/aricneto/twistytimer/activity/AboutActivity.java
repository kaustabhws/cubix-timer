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
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/aricneto/TwistyTimer"));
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
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(ThemeUtils.getPreferredTheme());

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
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
        translatorsButton.setOnClickListener(clickListener);
    }
}
