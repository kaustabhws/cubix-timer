package com.aricneto.twistytimer.activity;

import android.Manifest;
import android.app.Activity;
import com.aricneto.twistytimer.utils.NavigationColors;
import com.tiltingsheet.TiltSheetPresets;
import com.tiltingsheet.view.TiltSheetAnimator;
import com.tiltingsheet.view.TiltableHost;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import android.text.Html;
import android.util.Log;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.animation.ValueAnimator;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.Toast;

import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistify.BuildConfig;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.database.DatabaseHandler;
import com.aricneto.twistytimer.fragment.AlgListFragment;
import com.aricneto.twistytimer.fragment.TimerFragment;
import com.aricneto.twistytimer.fragment.TimerFragmentMain;
import com.aricneto.twistytimer.fragment.dialog.ExportImportDialog;
import com.aricneto.twistytimer.fragment.dialog.PuzzleChooserDialog;
import com.aricneto.twistytimer.fragment.dialog.SchemeSelectDialogMain;
import com.aricneto.twistytimer.fragment.dialog.ThemeSelectDialog;
import com.aricneto.twistytimer.items.Solve;
import com.aricneto.twistytimer.listener.OnBackPressedInFragmentListener;
import com.aricneto.twistytimer.puzzle.TrainerScrambler;
import com.aricneto.twistytimer.utils.ExportImportUtils;
import com.aricneto.twistytimer.utils.LocaleUtils;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.puzzle.PracticeEvents;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.StoreUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;

import org.joda.time.DateTime;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;


import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_COMMENT;
import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_DATE;
import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_PENALTY;
import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_SCRAMBLE;
import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_SUBTYPE;
import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_TIME;
import static com.aricneto.twistytimer.database.DatabaseHandler.IDX_TYPE;
import static com.aricneto.twistytimer.database.DatabaseHandler.ProgressListener;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIMES_MODIFIED;
import static com.aricneto.twistytimer.utils.TTIntent.CATEGORY_TIME_DATA_CHANGES;
import static com.aricneto.twistytimer.utils.TTIntent.broadcast;

public class MainActivity extends TimerActivity
        implements TiltableHost, ExportImportDialog.ExportImportCallbacks,
        PuzzleChooserDialog.PuzzleCallback {
    /**
     * Flag to enable debug logging for this class.
     */
    private static final boolean DEBUG_ME = false;

    /**
     * A "tag" to identify this class in log messages.
     */
    private static final String TAG = MainActivity.class.getSimpleName();

    private static final int DEBUG_ID         = 11;
    private static final int TIMER_ID         = 1;
    private static final int THEME_ID         = 2;
    private static final int SCHEME_ID        = 9;
    private static final int OLL_ID           = 6;
    private static final int PLL_ID           = 7;
    private static final int EXPORT_IMPORT_ID = 10;
    private static final int ABOUT_ID         = 4;
    private static final int SETTINGS_ID      = 5;
    private static final int TRAINER_OLL_ID      = 14;
    private static final int TRAINER_PLL_ID      = 15;
    private static final int ALGORITHM_PRACTICE_ID = 16;


    private static final int REQUEST_SETTING           = 42;
    private static final int REQUEST_ABOUT             = 23;
    private static final int STORAGE_PERMISSION_CODE   = 11;

    private static final int EXPORT_BACKUP      = 50;
    private static final int EXPORT_EXTERNAL    = 51;
    private static final int IMPORT_BACKUP      = 60;
    private static final int IMPORT_EXTERNAL    = 61;

    /**
     * The fragment tag identifying the export/import dialog fragment.
     */
    private static final String FRAG_TAG_EXIM_DIALOG = "export_import_dialog";

    // NOTE: Loader IDs used by fragments need to be unique within the context of an activity that
    // creates those fragments. Therefore, it is safer to define all of the IDs in the same place.

    /**
     * The loader ID for the loader that loads data presented in the statistics table on the timer
     * graph fragment and the summary statistics on the timer fragment.
     */
    public static final int STATISTICS_LOADER_ID = 101;

    /**
     * The loader ID for the loader that loads chart data presented in on the timer graph fragment.
     */
    public static final int CHART_DATA_LOADER_ID = 102;

    /**
     * The loader ID for the loader that loads the list of solve times for the timer list fragment.
     */
    public static final int TIME_LIST_LOADER_ID = 103;

    /**
     * The loader ID for the loader that loads the list of algorithms for the algorithm list
     * fragment.
     */
    public static final int ALG_LIST_LOADER_ID = 104;


    SmoothActionBarDrawerToggle mDrawerToggle;
    FragmentManager             fragmentManager;
    DrawerLayout                mDrawerLayout;



    private String mExportPuzzleType = "";
    private String mExportPuzzleCategory = "";

    /**
     * Sets drawer lock mode
     * {@code DrawerLayout.LOCK_MODE_LOCKED_CLOSED} for force closed and
     * {@code DrawerLayout.LOCK_MODE_LOCKED_UNDEFINED} for default behaviour
     */
    public void setDrawerLock(int lockMode) {
        mDrawerLayout.setDrawerLockMode(lockMode);
    }

    public void openDrawer() {
        mDrawerLayout.openDrawer(androidx.core.view.GravityCompat.START);
    }

    public void closeDrawer() {
        mDrawerLayout.closeDrawers();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!isTimerActiveForLink() && handleScrambleLink(intent)) {
            setIntent(new Intent(this, MainActivity.class));
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.main_activity_container, TimerFragmentMain.newInstance(
                            PuzzleUtils.TYPE_333, "Normal", TimerFragment.TIMER_MODE_TIMER,
                            TrainerScrambler.TrainerSubset.OLL), "fragment_main").commit();
        }
    }

    private int activeTheme;

    private boolean isTimerActiveForLink() {
        var main = getSupportFragmentManager().findFragmentByTag("fragment_main");
        if (main != null) {
            for (var fragment : main.getChildFragmentManager().getFragments())
                if (fragment instanceof TimerFragment timer && timer.isBusy()) return true;
        }
        return false;
    }

    private boolean handleScrambleLink(Intent intent) {
        if (!Intent.ACTION_VIEW.equals(intent.getAction())) return false;
        var uri = intent.getData();
        String moves = com.aricneto.twistytimer.puzzle.ScrambleQueue.validate(uri);
        if (moves == null) return false;
        String type = uri.getLastPathSegment();
        Prefs.edit().putString(R.string.pk_last_used_puzzle, type).apply();
        Prefs.getPrefs().edit().putString("sharedScramble." + type, moves).apply();
        intent.setData(null);
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (DEBUG_ME) Log.d(TAG, "updateLocale(savedInstanceState="
                + savedInstanceState + "): " + this);

        activeTheme = ThemeUtils.getPreferredTheme();
        int selectedTheme = activeTheme;
        setTheme(selectedTheme);
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            // Android draws the next cold-start window before it can read our preferences.
            getSplashScreen().setSplashScreenTheme(selectedTheme);
        }

        // Set text styling
        if (!Prefs.getString(R.string.pk_text_style, "default").equals("default")) {
            getTheme().applyStyle(ThemeUtils.getPreferredTextStyle(), true);
        }

        // Set navigation bar tint
        if (Prefs.getBoolean(R.string.pk_tint_navigation_bar, false)) {
            getTheme().applyStyle(R.style.TintedNavigationBar, true);
            // Set navigation bar icon tint
            if (ThemeUtils.fetchAttrBool(this, ThemeUtils.getPreferredTheme(), R.styleable.BaseTwistyTheme_isLightTheme)) {
                getTheme().applyStyle(R.style.LightNavBarIconStyle, true);
            }
        }



        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);


        fragmentManager = getSupportFragmentManager();

        if (savedInstanceState == null) {
            handleScrambleLink(getIntent());
            fragmentManager
                .beginTransaction()
                .replace(R.id.main_activity_container, TimerFragmentMain.newInstance(PuzzleUtils.TYPE_333, "Normal", TimerFragment.TIMER_MODE_TIMER, TrainerScrambler.TrainerSubset.OLL), "fragment_main")
                .commit();
        }

        handleDrawer(savedInstanceState);
        sheetAnimator.attach(mDrawerLayout, savedInstanceState);
    }

    /* NOTE: Leaving this here (commented out) as it may be useful again (probably soon).
    @Override
    protected void onResume() {
        if (DEBUG_ME) Log.d(TAG, "onResume(): " + this);
        super.onResume();
        if (activeTheme != ThemeUtils.getPreferredTheme() && !isTimerActiveForLink()) {
            recreate();
            return;
        }
    }

    @Override
    protected void onPause() {
        // Method overridden just for logging. Tracing issues on return from "Settings".
        if (DEBUG_ME) Log.d(TAG, "onPause(): " + this);
        super.onPause();
    }

    @Override
    protected void onStart() {
        // Method overridden just for logging. Tracing issues on return from "Settings".
        if (DEBUG_ME) Log.d(TAG, "onStart(): " + this);
        super.onStart();
    }

    @Override
    protected void onStop() {
        // Method overridden just for logging. Tracing issues on return from "Settings".
        if (DEBUG_ME) Log.d(TAG, "onStop(): " + this);
        super.onStop();
    }
   */

    private final TiltSheetAnimator sheetAnimator =
            new TiltSheetAnimator(TiltSheetPresets.INSTANCE.getRecessedSheet(), false);

    @Override
    public void onSheetScaleImmediate(float scale) {
        sheetAnimator.onSheetScaleImmediate(scale);
    }

    @Override
    public void animateSheetScale(float targetScale) {
        sheetAnimator.animateSheetScale(targetScale);
    }

    private int drawerDestination = TIMER_ID;
    private final java.util.Map<Integer, TextView> destinationRows = new java.util.HashMap<>();
    private NavigationColors drawerColors;

    private void handleDrawer(Bundle savedInstanceState) {
        mDrawerLayout = findViewById(R.id.root);
        mDrawerLayout.setBackground(ThemeUtils.fetchBackgroundGradient(this, ThemeUtils.getPreferredTheme()));
        drawerColors = new NavigationColors(this);
        View drawer = findViewById(R.id.navigation);
        drawer.setBackgroundColor(androidx.core.graphics.ColorUtils.setAlphaComponent(drawerColors.surface, 193));
        android.widget.ImageButton close = findViewById(R.id.drawer_close_button);
        close.setImageTintList(android.content.res.ColorStateList.valueOf(drawerColors.foreground));
        androidx.appcompat.widget.TooltipCompat.setTooltipText(close, close.getContentDescription());
        close.setOnClickListener(view -> closeDrawer());
        ((TextView) findViewById(R.id.drawer_tools_heading)).setTextColor(drawerColors.foreground);
        if (savedInstanceState != null) drawerDestination = savedInstanceState.getInt("drawerDestination", TIMER_ID);
        bindDestination(R.id.drawer_timer_id, TIMER_ID);
        bindSection(R.id.drawer_trainer_group, R.id.trainer_items, "trainerExpanded", savedInstanceState);
        bindDestination(R.id.drawer_trainer_oll_id, TRAINER_OLL_ID);
        bindDestination(R.id.drawer_trainer_pll_id, TRAINER_PLL_ID);
        bindDestination(R.id.drawer_algorithm_practice, ALGORITHM_PRACTICE_ID);
        bindSection(R.id.drawer_algorithm_group, R.id.algorithms_items, "algorithmsExpanded", savedInstanceState);
        bindDestination(R.id.drawer_oll_id, OLL_ID);
        bindDestination(R.id.drawer_pll_id, PLL_ID);
        bindDestination(R.id.drawer_export_import_id, EXPORT_IMPORT_ID);
        bindDestination(R.id.drawer_theme_id, THEME_ID);
        bindDestination(R.id.drawer_scheme_id, SCHEME_ID);
        bindDestination(R.id.drawer_settings_id, SETTINGS_ID);
        bindDestination(R.id.drawer_about_id, ABOUT_ID);
        if (BuildConfig.DEBUG) {
            findViewById(R.id.drawer_debug).setVisibility(View.VISIBLE);
            bindDestination(R.id.drawer_debug, DEBUG_ID);
        }
        mDrawerToggle = new SmoothActionBarDrawerToggle(
                this, mDrawerLayout, null, R.string.drawer_open, R.string.drawer_close);
        mDrawerLayout.addDrawerListener(mDrawerToggle);
    }

    private void bindDestination(int row, int destination) {
        TextView entry = findViewById(row);
        destinationRows.put(destination, entry);
        styleDrawerRow(entry, drawerDestination == destination);
        entry.setOnClickListener(view -> {
            if (destination == TIMER_ID || destination == TRAINER_OLL_ID || destination == TRAINER_PLL_ID
                    || destination == OLL_ID || destination == PLL_ID) {
                styleDrawerRow(destinationRows.get(drawerDestination), false);
                drawerDestination = destination;
                styleDrawerRow(entry, true);
            }
            selectDestination(destination);
            mDrawerLayout.closeDrawers();
        });
    }

    private void styleDrawerRow(TextView row, boolean selected) {
        int textColor = selected ? drawerColors.onAccent : drawerColors.foreground;
        row.setTextColor(textColor);
        row.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(textColor));
        row.setBackground(selected ? NavigationColors.rounded(drawerColors.accent, dp(16)) : null);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void bindSection(int row, int group, String key, Bundle state) {
        TextView header = findViewById(row);
        styleDrawerRow(header, false);
        View children = findViewById(group);
        boolean expanded = state != null && state.getBoolean(key);
        Drawable arrow = header.getCompoundDrawablesRelative()[2].mutate();
        arrow.setLevel(expanded ? 10000 : 0);
        header.setSelected(expanded);
        children.setVisibility(expanded ? View.VISIBLE : View.GONE);
        ValueAnimator animation = new ValueAnimator();
        animation.setInterpolator(new AccelerateDecelerateInterpolator());
        header.setOnClickListener(view -> {
            boolean expand = !header.isSelected();
            header.setSelected(expand);
            animation.cancel();
            animation.removeAllUpdateListeners();

            // Measure both children together, even when reversing a partial expansion.
            children.setVisibility(View.VISIBLE);
            int width = View.MeasureSpec.makeMeasureSpec(header.getWidth(), View.MeasureSpec.EXACTLY);
            children.measure(width, View.MeasureSpec.UNSPECIFIED);
            int height = children.getMeasuredHeight();
            float start = arrow.getLevel() / 10000f;
            float end = expand ? 1f : 0f;
            animation.setFloatValues(start, end);
            animation.setDuration(Math.round(200 * Math.abs(end - start)));
            animation.addUpdateListener(frame -> {
                float fraction = (float) frame.getAnimatedValue();
                arrow.setLevel(Math.round(10000 * fraction));
                ViewGroup.LayoutParams params = children.getLayoutParams();
                params.height = fraction == 1f ? ViewGroup.LayoutParams.WRAP_CONTENT
                        : Math.round(height * fraction);
                children.setLayoutParams(params);
                if (!expand && fraction == 0f) children.setVisibility(View.GONE);
            });
            animation.start();
        });
    }

    private void showTimerPage() {
        fragmentManager.beginTransaction()
                .replace(R.id.main_activity_container, TimerFragmentMain.newInstance(
                        PuzzleUtils.TYPE_333, "Normal", TimerFragment.TIMER_MODE_TIMER,
                        TrainerScrambler.TrainerSubset.PLL), "fragment_main")
                .commit();
    }

    private void selectDestination(int id) {
        switch (id) {
            case TIMER_ID:
                mDrawerToggle.runWhenIdle(this::showTimerPage);
                break;

            case ALGORITHM_PRACTICE_ID:
                mDrawerToggle.runWhenIdle(() -> PracticeEvents.open(this,
                        PuzzleUtils.TYPE_ALGORITHM_PRACTICE, type -> {
                            Prefs.edit().putString(R.string.pk_last_used_puzzle, type).apply();
                            styleDrawerRow(destinationRows.get(drawerDestination), false);
                            drawerDestination = TIMER_ID;
                            styleDrawerRow(destinationRows.get(TIMER_ID), true);
                            showTimerPage();
                        }));
                break;

            case TRAINER_OLL_ID:
                mDrawerToggle.runWhenIdle(new Runnable() {
                    @Override
                    public void run() {
                        fragmentManager
                                .beginTransaction()
                                .replace(R.id.main_activity_container,
                                         TimerFragmentMain.newInstance(TrainerScrambler.TrainerSubset.OLL.name(), "Normal", TimerFragment.TIMER_MODE_TRAINER, TrainerScrambler.TrainerSubset.OLL), "fragment_main")
                                .commit();
                    }
                });
                break;

            case TRAINER_PLL_ID:
                mDrawerToggle.runWhenIdle(new Runnable() {
                    @Override
                    public void run() {
                        fragmentManager
                                .beginTransaction()
                                .replace(R.id.main_activity_container,
                                         TimerFragmentMain.newInstance(TrainerScrambler.TrainerSubset.PLL.name(), "Normal", TimerFragment.TIMER_MODE_TRAINER, TrainerScrambler.TrainerSubset.PLL), "fragment_main")
                                .commit();
                    }
                });
                break;

            case OLL_ID:
                mDrawerToggle.runWhenIdle(new Runnable() {
                    @Override
                    public void run() {
                        fragmentManager
                                .beginTransaction()
                                .replace(R.id.main_activity_container,
                                         AlgListFragment.newInstance(DatabaseHandler.SUBSET_OLL),
                                         "fragment_algs_oll")
                                .commit();
                    }
                });
                break;

            case PLL_ID:
                mDrawerToggle.runWhenIdle(new Runnable() {
                    @Override
                    public void run() {
                        fragmentManager
                                .beginTransaction()
                                .replace(R.id.main_activity_container,
                                         AlgListFragment.newInstance(DatabaseHandler.SUBSET_PLL),
                                         "fragment_algs_pll")
                                .commit();
                    }
                });
                break;

            case EXPORT_IMPORT_ID:
                ExportImportDialog.newInstance()
                        .show(fragmentManager, FRAG_TAG_EXIM_DIALOG);
                break;

            case THEME_ID:
                ThemeSelectDialog.newInstance().show(fragmentManager, "theme_dialog");
                break;

            case SCHEME_ID:
                SchemeSelectDialogMain.newInstance()
                        .show(fragmentManager, "scheme_dialog");
                break;

            case SETTINGS_ID:
                mDrawerToggle.runWhenIdle(new Runnable() {
                    @Override
                    public void run() {
                        startActivityForResult(new Intent(
                                                       getApplicationContext(), SettingsActivity.class),
                                               REQUEST_SETTING);
                    }
                });
                break;

            case ABOUT_ID:
                mDrawerToggle.runWhenIdle(new Runnable() {
                    @Override
                    public void run() {
                        startActivityForResult(new Intent(getApplicationContext(),
                                                          AboutActivity.class), REQUEST_ABOUT);
                    }
                });
                break;

            case DEBUG_ID:
                if (BuildConfig.DEBUG) {
                    Random rand = new Random();
                    DatabaseHandler dbHandler = TwistyTimer.getDBHandler();
                    for (int i = 0; i < 10000; i++) {
                        dbHandler.addSolve(new Solve(30000 + rand.nextInt(6000), "333",
                                                     "|<<# DEBUG #>>|", 165165l+(i*10), "", 0, "", rand.nextBoolean()));
                    }
                }
                break;
        }

    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (DEBUG_ME) Log.d(TAG, "onActivityResult(requestCode=" + requestCode
                + ", resultCode=" + resultCode + ", data=" + data + "): " + this);
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_SETTING) {
            if (DEBUG_ME) {
                Log.d(TAG, "  Returned from 'Settings'. Will recreate activity.");
            }
            onRecreateRequired();
        } else if ((requestCode == EXPORT_BACKUP || requestCode == EXPORT_EXTERNAL)
                && resultCode == Activity.RESULT_OK) {
            if (data.getData() != null) {
                Uri uri = data.getData();
                Log.d(TAG, "EXPORT : " + uri.toString());
                Log.d(TAG, "EXPORT : " + mExportPuzzleType + "," + mExportPuzzleCategory);

                new ExportSolves(this,
                        (requestCode == EXPORT_BACKUP ? ExportImportDialog.EXIM_FORMAT_BACKUP
                                : ExportImportDialog.EXIM_FORMAT_EXTERNAL),
                        uri, mExportPuzzleType, mExportPuzzleCategory)
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
            }
        } else if ((requestCode == IMPORT_BACKUP || requestCode == IMPORT_EXTERNAL)
                && resultCode == Activity.RESULT_OK) {
            if (data.getData() != null) {
                Uri uri = data.getData();
                Log.d(TAG, "IMPORT : " + uri.toString());
                Log.d(TAG, "IMPORT : " + mExportPuzzleType + "," + mExportPuzzleCategory);

                new ImportSolves(this,
                        (requestCode == IMPORT_BACKUP ? ExportImportDialog.EXIM_FORMAT_BACKUP
                                : ExportImportDialog.EXIM_FORMAT_EXTERNAL),
                        uri, mExportPuzzleType, mExportPuzzleCategory)
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
            }
        }
    }

    /**
     * Handles the need to recreate this activity due to a major change affecting the activity and
     * its fragments. For example, if the theme is changed by {@link ThemeSelectDialog}, or if
     * unknown changes have been made to the preferences in {@link SettingsActivity}.
     */
    public void onRecreateRequired() {
        if (DEBUG_ME) Log.d(TAG, "onRecreationRequired(): " + this);

        // IMPORTANT: If this is not posted to the message queue, i.e., if "recreate()" is simply
        // called directly from "onRecreateRequired()" (or even if a flag is set here and
        // "recreate()" is called later from "onResume()", the recreation goes very wrong. After
        // the newly created activity instance calls "onResume()" it immediately calls "onPause()"
        // for no apparent reason whatsoever. The activity is clearly not "paused", as it the UI is
        // perfectly responsive. However, the next time it actually needs to pause, an exception is
        // logged complaining, "Performing pause of activity that is not resumed".
        //
        // Perhaps the issue is caused by an incorrect synchronisation of the destruction of the
        // old activity and the creation of the new activity. Whatever, simply posting the
        // "recreate()" call here seems to fix this. After posting, the (old) activity will
        // continue on and reach "onResume()" before then going through an orderly shutdown and
        // the new activity will be created and settle properly at "onResume()".
        new Handler().post(new Runnable() {
            @Override
            public void run() {
                if (DEBUG_ME) Log.d(TAG, "  Activity.recreate() NOW!: " + this);
                recreate();
            }
        });
    }

    @Override
    protected boolean handleBack() {
        if (DEBUG_ME) Log.d(TAG, "onBackPressed()");

        if (mDrawerLayout.isDrawerOpen(androidx.core.view.GravityCompat.START)) {
            mDrawerLayout.closeDrawers();
            return true;
        }

        final Fragment mainFragment = fragmentManager.findFragmentByTag("fragment_main");

        if (mainFragment instanceof OnBackPressedInFragmentListener) { // => not null
            // If the main fragment is open, let it and its "child" fragments consume the "Back"
            // button press if necessary.
            if (((OnBackPressedInFragmentListener) mainFragment).onBackPressedInFragment()) {
                // Button press was consumed. Stop here.
                return true;
            }
        }

        return false;
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleUtils.updateLocale(newBase));
    }

    @Override
    protected void onDestroy() {
        if (DEBUG_ME) Log.d(TAG, "onDestroy(): " + this);
        sheetAnimator.detach();
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_overview, menu);

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (DEBUG_ME) Log.d(TAG, "onSaveInstanceState(): " + this);
        outState.putInt("drawerDestination", drawerDestination);
        outState.putBoolean("trainerExpanded", findViewById(R.id.drawer_trainer_group).isSelected());
        outState.putBoolean("algorithmsExpanded", findViewById(R.id.drawer_algorithm_group).isSelected());
        sheetAnimator.onSaveInstanceState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onImportSolveTimes(int fileFormat, String puzzleType, String puzzleCategory) {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");

        mExportPuzzleType = puzzleType;
        mExportPuzzleCategory = puzzleCategory;

        if (fileFormat == ExportImportDialog.EXIM_FORMAT_BACKUP) {
            startActivityForResult(intent, IMPORT_BACKUP);
        } else if (fileFormat == ExportImportDialog.EXIM_FORMAT_EXTERNAL) {
            startActivityForResult(intent, IMPORT_EXTERNAL);
        }
    }

    @Override
    public void onExportSolveTimes(int fileFormat, String puzzleType, String puzzleCategory) {
        if (!StoreUtils.isExternalStorageWritable()) {
            return;
        }

        if (fileFormat == ExportImportDialog.EXIM_FORMAT_BACKUP) {
            // Expect that all other parameters are null, otherwise something is very wrong.
            if (puzzleType != null || puzzleCategory != null) {
                throw new RuntimeException("Bug in the export code for the back-up format!");
            }

            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, ExportImportUtils.getBackupFileNameForExport());

            mExportPuzzleType = "";
            mExportPuzzleCategory = "";

            startActivityForResult(intent, EXPORT_BACKUP);
        } else if (fileFormat == ExportImportDialog.EXIM_FORMAT_EXTERNAL) {
            // Expect that all other parameters are non-null, otherwise something is very wrong.
            if (puzzleType == null || puzzleCategory == null) {
                throw new RuntimeException("Bug in the export code for the external format!");
            }

            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE,
                    ExportImportUtils.getExternalFileNameForExport(puzzleType, puzzleCategory));

            mExportPuzzleType = puzzleType;
            mExportPuzzleCategory = puzzleCategory;

            startActivityForResult(intent, EXPORT_EXTERNAL);
        } else {
            Log.e(TAG, "Unknown export file format: " + fileFormat);
        }
    }

    /**
     * Handles the call-back from a fragment when a puzzle type and/or category are selected. This
     * is used for communication between the export/import fragments. The "source" fragment should
     * set the {@code tag} to the value of the fragment tag that this activity uses to identify
     * the "destination" fragment. This activity will then forward this notification to that
     * fragment, which is expected to implement this same interface method.
     */
    @Override
    public void onPuzzleSelected(
            @NonNull String tag, @NonNull String puzzleType, @NonNull String puzzleCategory) {
        // This "relay" scheme ensures that this activity is not embroiled in the gory details of
        // what the "destinationFrag" wanted with the puzzle type/category.
        final Fragment destinationFrag = fragmentManager.findFragmentByTag(tag);

        if (destinationFrag instanceof PuzzleChooserDialog.PuzzleCallback) {
            ((PuzzleChooserDialog.PuzzleCallback) destinationFrag)
                    .onPuzzleSelected(tag, puzzleType, puzzleCategory);
        } else {
            // This is not expected unless there is a bug to be fixed.
            Log.e(TAG, "onFileSelection(): Unknown or incompatible fragment: " + tag);
        }
    }

    private static final String BACKUP_ALGORITHM_ROW = "@algorithm-v1";

    private static class ExportSolves extends AsyncTask<Void, Integer, Boolean> {

        private final Activity  mContext;
        private final int      mFileFormat;
        private final Uri      mUri;
        private final String   mPuzzleType;
        private final String   mPuzzleCategory;

        private TimerDialog mProgressDialog;

        /**
         * Creates a new task for exporting solve times to a file.
         *
         * @param context
         *     The context required to access resources and to report progress.
         * @param fileFormat
         *     The solve file format, must be {@link ExportImportDialog#EXIM_FORMAT_EXTERNAL}, or
         *     {@link ExportImportDialog#EXIM_FORMAT_BACKUP}.
         * @param uri
         *     The uri to which to export the solve times.
         * @param puzzleType
         *     The type of the puzzle whose times will be exported. This is required when
         *     {@code fileFormat} is {@code EXIM_FORMAT_EXTERNAL}. For {@code EXIM_FORMAT_BACKUP},
         *     it may be {@code null}, as it will not be used.
         * @param puzzleCategory
         *     The category (subtype) of the puzzle whose times will be exported. Required when
         *     {@code fileFormat} is {@code EXIM_FORMAT_EXTERNAL}. For {@code EXIM_FORMAT_BACKUP},
         *     it may be {@code null}, as it will not be used.
         */
        public ExportSolves(Activity context, int fileFormat, Uri uri,
                            String puzzleType, String puzzleCategory) {
            mContext = context;
            mFileFormat = fileFormat;
            mUri = uri;
            mPuzzleType = puzzleType;
            mPuzzleCategory = puzzleCategory;
        }

        @Override
        protected void onPreExecute() {
            mProgressDialog = ThemeUtils.roundDialog(mContext, new TimerDialog(mContext)
                .content(R.string.export_progress_title)
                .progress()
                .cancelable(false));
            mProgressDialog.show();
            super.onPreExecute();
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            if (mProgressDialog.isShowing()) {
                if (values.length > 1) {
                    // values[1] is the number of solve times, which could legitimately be zero.
                    // Do not set max. to zero or it will display "NaN".
                    mProgressDialog.setMaxProgress(Math.max(values[1], 1));
                }
                mProgressDialog.setProgress(values[0]);
            }
        }

        @Override
        protected Boolean doInBackground(Void... voids) {
            Boolean returnCode;
            int exports = 0;

            try {
                final DatabaseHandler handler = TwistyTimer.getDBHandler();
                final OutputStream os = mContext.getContentResolver().openOutputStream(mUri);
                final OutputStreamWriter out = new OutputStreamWriter(os);

                if (mFileFormat == ExportImportDialog.EXIM_FORMAT_BACKUP) {
                    String csvHeader
                            = "Puzzle,Category,Time(millis),Date(millis),Scramble,Penalty,Comment\n";
                    try (Cursor cursor = handler.getAllSolves();
                         Cursor algorithms = handler.getAlgorithmSettings();
                         CSVWriter writer = new CSVWriter(out, ';', '"', '"', "\n")) {
                        publishProgress(0, cursor.getCount() + algorithms.getCount());
                        out.write(csvHeader);
                        while (cursor.moveToNext()) {
                            writer.writeNext(new String[] {
                                    cursor.getString(IDX_TYPE), cursor.getString(IDX_SUBTYPE),
                                    cursor.getString(IDX_TIME), cursor.getString(IDX_DATE),
                                    cursor.getString(IDX_SCRAMBLE), cursor.getString(IDX_PENALTY),
                                    cursor.getString(IDX_COMMENT)
                            });
                            publishProgress(++exports);
                        }
                        while (algorithms.moveToNext()) {
                            writer.writeNext(new String[] {
                                    BACKUP_ALGORITHM_ROW, algorithms.getString(0),
                                    algorithms.getString(1), algorithms.getString(2),
                                    algorithms.getString(3)
                            });
                            publishProgress(++exports);
                        }
                        if (writer.checkError()) throw new IOException("Unable to write backup");
                    }
                    returnCode = true;
                } else if (mFileFormat == ExportImportDialog.EXIM_FORMAT_EXTERNAL) {
                    Cursor cursor = handler.getAllSolvesFrom(mPuzzleType, mPuzzleCategory);

                    try {
                        publishProgress(0, cursor.getCount());

                        while (cursor.moveToNext()) {
                            int value = cursor.getInt(IDX_TIME);
                            String result = PuzzleUtils.TYPE_333_FMC.equals(mPuzzleType)
                                    ? Integer.toString(value / 1000)
                                    : PuzzleUtils.convertTimeToString(value, PuzzleUtils.FORMAT_DEFAULT);
                            String csvValues
                                    = '"' + result
                                    + "\";\"" + cursor.getString(IDX_SCRAMBLE)
                                    + "\";\"" + new DateTime(cursor.getLong(IDX_DATE)).toString()
                                    + '"';

                            // Add optional "DNF" in fourth field.
                            if (cursor.getInt(IDX_PENALTY) == PuzzleUtils.PENALTY_DNF) {
                                csvValues += ";\"DNF\"";
                            }

                            csvValues += '\n';

                            out.write(csvValues);
                            exports++;
                            publishProgress(exports);
                        }
                    } finally {
                        cursor.close();
                        out.close();
                    }
                    returnCode = true;
                } else {
                    Log.e(TAG, "Unknown export file format: " + mFileFormat);
                    returnCode = false;
                }
            } catch (IOException e) {
                returnCode = false;
                Log.d("ERROR", "IOException: " + e.getMessage());
            }

            return returnCode;
        }

        @Override
        protected void onPostExecute(Boolean isExported) {
            if (mProgressDialog.isShowing()) {
                mProgressDialog.setActionButton(android.content.DialogInterface.BUTTON_POSITIVE, R.string.action_done);

                if (isExported) {
                    mProgressDialog.setContent(
                            Html.fromHtml(mContext.getString(R.string.export_progress_complete_wo_to)));
                    // Optional share action
                    mProgressDialog.setActionButton(android.content.DialogInterface.BUTTON_NEUTRAL, R.string.list_options_item_share);
                    mProgressDialog.onNeutral((dialog, which) -> {
                        Intent shareIntent = new Intent(Intent.ACTION_SEND);

                        shareIntent.setAction(Intent.ACTION_SEND);
                        shareIntent.putExtra(Intent.EXTRA_STREAM, mUri);
                        shareIntent.setType("application/octet-stream");

                        // FileProvider can sometimes crash devices lower than Lollipop
                        // due to permission issues, so we have to do some magic to the intent
                        // This is explained in a Medium post by @quiro91
                        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.LOLLIPOP) {
                            shareIntent.setClipData(ClipData.newRawUri("", mUri));
                            shareIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        }

                        mContext.startActivity(Intent.createChooser(shareIntent, "Share"));
                    });
                } else {
                    mProgressDialog.setContent(R.string.export_progress_error);
                }
            }
        }
    }

    private static class ImportSolves extends AsyncTask<Void, Integer, Void> {

        private final Context  mContext;
        private final int      mFileFormat;
        private final Uri      mUri;
        private final String   mPuzzleType;
        private final String   mPuzzleCategory;

        private TimerDialog mProgressDialog;
        private int parseErrors = 0;
        private int restoredAlgorithms;
        private int duplicates  = 0;
        private int successes   = 0;

        /**
         * Creates a new task for importing solve times from a file.
         *
         * @param context
         *     The context required to access resources and to report progress.
         * @param uri
         *     The file uri from which to import the solve times.
         * @param fileFormat
         *     The solve file format, must be {@link ExportImportDialog#EXIM_FORMAT_EXTERNAL}, or
         *     {@link ExportImportDialog#EXIM_FORMAT_BACKUP}.
         * @param puzzleType
         *     The type of the puzzle whose times will be imported. This is required when
         *     {@code fileFormat} is {@code EXIM_FORMAT_EXTERNAL}. For {@code EXIM_FORMAT_BACKUP},
         *     it may be {@code null}, as it will not be used.
         * @param puzzleCategory
         *     The category (subtype) of the puzzle whose times will be imported. Required when
         *     {@code fileFormat} is {@code EXIM_FORMAT_EXTERNAL}. For {@code EXIM_FORMAT_BACKUP},
         *     it may be {@code null}, as it will not be used.
         */
        public ImportSolves(Context context, int fileFormat, Uri uri,
                            String puzzleType, String puzzleCategory) {
            mContext = context;
            mFileFormat = fileFormat;
            mUri = uri;
            mPuzzleType = puzzleType;
            mPuzzleCategory = puzzleCategory;
        }

        @Override
        protected void onPreExecute() {
            mProgressDialog = ThemeUtils.roundDialog(mContext, new TimerDialog(mContext)
                .content(R.string.import_progress_title)
                .progress()
                .cancelable(false));
            mProgressDialog.show();
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            if (mProgressDialog.isShowing()) {
                if (values.length > 1) {
                    // values[1] is the number of solve times, which could legitimately be zero.
                    // Do not set max. to zero or it will display "NaN".
                    mProgressDialog.setMaxProgress(Math.max(values[1], 1));
                }
                mProgressDialog.setProgress(values[0]);
            }
        }

        @Override
        protected Void doInBackground(Void... voids) {
            List<Solve> solveList = new ArrayList<>();
            List<String[]> algorithmRows = new ArrayList<>();

            try {
                InputStream is = mContext.getContentResolver().openInputStream(mUri);
                InputStreamReader isr = new InputStreamReader(is);
                BufferedReader br = new BufferedReader(isr);
                CSVReader csvReader = new com.opencsv.CSVReaderBuilder(br)
                        .withCSVParser(new com.opencsv.CSVParserBuilder()
                                .withSeparator(';')
                                .withStrictQuotes(true)
                                .withEscapeChar(mFileFormat == ExportImportDialog.EXIM_FORMAT_BACKUP ? '\0' : '\\')
                                .build())
                        .build();
                String[] line;

                if (mFileFormat == ExportImportDialog.EXIM_FORMAT_BACKUP) {
                    // throw away the header
                    csvReader.readNext();

                    while ((line = csvReader.readNext()) != null) {
                        try {
                            if (line.length == 5 && BACKUP_ALGORITHM_ROW.equals(line[0])) {
                                algorithmRows.add(line);
                                continue;
                            }
                            // Trainer sessions use IDs outside the puzzle picker.
                            if (line.length < 7 || !(PuzzleUtils.isSupportedPuzzle(line[0])
                                    || DatabaseHandler.SUBSET_OLL.equals(line[0])
                                    || DatabaseHandler.SUBSET_PLL.equals(line[0]))) {
                                parseErrors++;
                                continue;
                            }
                            solveList.add(new Solve(
                                Integer.parseInt(line[2]),
                                com.aricneto.twistytimer.puzzle.PracticeEvents.legacyType(line[0], line[1]),
                                line[1], Long.parseLong(line[3]),
                                line[4], Integer.parseInt(line[5]), line[6], true));
                        } catch (Exception e) {
                            parseErrors++;
                        }
                    }
                } else if (mFileFormat == ExportImportDialog.EXIM_FORMAT_EXTERNAL) {
                    final long now = DateTime.now().getMillis();

                    while ((line = csvReader.readNext()) != null) {
                        if (line.length <= 4) {
                            try {
                                Log.d("IMPORTING EXTERNAL", "time: " + line[0]);

                                int time;
                                if (PuzzleUtils.TYPE_333_FMC.equals(mPuzzleType)) {
                                    time = line.length == 4 && "DNF".equals(line[3]) && "0".equals(line[0])
                                            ? 0 : com.aricneto.twistytimer.utils.MoveCount.parse(line[0]);
                                } else {
                                    time = PuzzleUtils.parseTime(line[0]);
                                }
                                String scramble = "";
                                long date = now;
                                int penalty = PuzzleUtils.NO_PENALTY;

                                if (line.length >= 2) {
                                    scramble = line[1];
                                }
                                if (line.length >= 3) {
                                    try {
                                        date = DateTime.parse(line[2]).getMillis();
                                    } catch (Exception e) {
                                        // "date" remains equal to "now".
                                        e.printStackTrace();
                                    }
                                }
                                // Optional fourth field (index 3) may contain "DNF". If it is
                                // something else, ignore it.
                                if (line.length >= 4 && "DNF".equals(line[3])) {
                                    penalty = PuzzleUtils.PENALTY_DNF;
                                }

                                solveList.add(new Solve(
                                        time, mPuzzleType, mPuzzleCategory,
                                        date, scramble, penalty, "", true));
                            } catch (Exception e) {
                                parseErrors++;
                            }
                        } else {
                            parseErrors++;
                        }
                    }
                } else {
                    Log.e(TAG, "Unknown import file format: " + mFileFormat);
                }

                final DatabaseHandler handler = TwistyTimer.getDBHandler();

                // Perform a bulk insertion of the solves.
                successes = handler.addSolves(mFileFormat, solveList, new ProgressListener() {
                            @Override
                            public void onProgress(int numCompleted, int total) {
                                publishProgress(numCompleted, total);
                            }
                        });
                duplicates = solveList.size() - successes;
                for (String[] row : algorithmRows) {
                    try {
                        int progress = Integer.parseInt(row[4]);
                        if (progress < 0 || progress > 100
                                || handler.restoreAlgorithmSettings(row[1], row[2], row[3], progress) == 0) {
                            parseErrors++;
                        } else {
                            restoredAlgorithms++;
                        }
                    } catch (NumberFormatException e) {
                        parseErrors++;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            return null;
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            if (mProgressDialog.isShowing()) {
                mProgressDialog.setActionButton(android.content.DialogInterface.BUTTON_POSITIVE, R.string.action_done);
                mProgressDialog.setContent(Html.fromHtml(
                        mContext.getString(R.string.import_progress_content)
                        + "<br><br><small><tt>"
                        + "<b>" + successes + "</b> "
                        + mContext.getString(R.string.import_progress_content_successful_imports)
                        + "<br><b>" + duplicates + "</b> "
                        + mContext.getString(R.string.import_progress_content_ignored_duplicates)
                        + "<br><b>" + parseErrors + "</b> "
                        + mContext.getString(R.string.import_progress_content_errors)
                        + (restoredAlgorithms > 0 ? "<br>" + mContext.getString(
                                R.string.import_algorithms_restored, restoredAlgorithms) : "")
                        + "</small></tt>"
                        + (successes > 0 ? "<br><br>" + mContext.getString(R.string.import_archive_hint) : "")));
            }
            if (restoredAlgorithms > 0) {
                broadcast(com.aricneto.twistytimer.utils.TTIntent.CATEGORY_ALG_DATA_CHANGES,
                        com.aricneto.twistytimer.utils.TTIntent.ACTION_ALGS_MODIFIED);
            }
            broadcast(CATEGORY_TIME_DATA_CHANGES, ACTION_TIMES_MODIFIED);
        }
    }

    // So the drawer doesn't lag when closing
    private class SmoothActionBarDrawerToggle extends ActionBarDrawerToggle {

        private Runnable runnable;

        public SmoothActionBarDrawerToggle(Activity activity, DrawerLayout drawerLayout, Toolbar toolbar, int openDrawerContentDescRes, int closeDrawerContentDescRes) {
            super(activity, drawerLayout, toolbar, openDrawerContentDescRes, closeDrawerContentDescRes);
        }

        @Override
        public void onDrawerStateChanged(int newState) {
            super.onDrawerStateChanged(newState);
            if (runnable != null && newState == DrawerLayout.STATE_IDLE) {
                runnable.run();
                runnable = null;
            }
        }

        public void runWhenIdle(Runnable runnable) {
            this.runnable = runnable;
        }
    }
}
