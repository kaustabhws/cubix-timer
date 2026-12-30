package com.aricneto.twistytimer.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceFragmentCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager.widget.ViewPager;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.utils.NavigationColors;
import com.aricneto.twistytimer.utils.TTIntent;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.aricneto.twistytimer.utils.TimerDialog;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicBoolean;

@RunWith(AndroidJUnit4.class)
public class NavigationTest {
    @Test
    public void solveSelectionRestoresStatusBarContrast() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(
                    activity -> {
                        WindowCompat.getInsetsController(
                                        activity.getWindow(), activity.getWindow().getDecorView())
                                .setAppearanceLightStatusBars(false);
                        TTIntent.broadcast(
                                TTIntent.CATEGORY_UI_INTERACTIONS,
                                TTIntent.ACTION_SELECTION_MODE_ON);
                    });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(
                    activity -> {
                        assertTrue(
                                WindowCompat.getInsetsController(
                                                activity.getWindow(),
                                                activity.getWindow().getDecorView())
                                        .isAppearanceLightStatusBars());
                        TTIntent.broadcast(
                                TTIntent.CATEGORY_UI_INTERACTIONS,
                                TTIntent.ACTION_SELECTION_MODE_OFF);
                    });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(
                    activity ->
                            assertTrue(
                                    !WindowCompat.getInsetsController(
                                                    activity.getWindow(),
                                                    activity.getWindow().getDecorView())
                                            .isAppearanceLightStatusBars()));
        }
    }

    @Test
    public void settingsInflatesWithStatisticsPreferences() {
        try (ActivityScenario<SettingsActivity> screen =
                ActivityScenario.launch(SettingsActivity.class)) {
            screen.onActivity(
                    activity -> {
                        activity.getSupportFragmentManager().executePendingTransactions();
                        PreferenceFragmentCompat fragment =
                                (PreferenceFragmentCompat)
                                        activity.getSupportFragmentManager()
                                                .findFragmentById(R.id.main_activity_container);
                        assertNotNull(fragment);
                        assertNotNull(
                                fragment.findPreference(
                                        activity.getString(R.string.pk_stat_trim_size)));
                    });
        }
    }

    @Test
    public void timerCanOpenCategoriesAndRenderStatistics() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                activity.getSupportFragmentManager().executePendingTransactions();
                activity.findViewById(R.id.nav_button_category).performClick();
                activity.getSupportFragmentManager().executePendingTransactions();
                DialogFragment category = (DialogFragment)
                        activity.getSupportFragmentManager().getFragments().stream()
                                .filter(fragment -> fragment instanceof DialogFragment)
                                .findFirst().orElseThrow(AssertionError::new);
                assertTrue(category.requireDialog().isShowing());
                category.dismissNow();

                ViewPager pager = activity.findViewById(R.id.pager);
                pager.setCurrentItem(2, false);
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(activity -> assertTrue(activity.findViewById(R.id.linechart).isShown()));
        }
    }

    @Test
    public void timerExtendsBehindSystemBarsAndSelectsIconTabs() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                View container = activity.findViewById(R.id.main_activity_container);
                View background = activity.findViewById(R.id.root);
                assertEquals(background.getHeight(), container.getHeight());
                WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(container);
                assertNotNull(insets);
                assertEquals(insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom,
                        container.getPaddingBottom());

                ViewGroup tabs = activity.findViewById(R.id.main_tabs);
                assertEquals(3, tabs.getChildCount());
                for (int index = 0; index < tabs.getChildCount(); index++) {
                    View tab = tabs.getChildAt(index);
                    assertNotNull(tab.getContentDescription());
                    assertTrue(!(tab.getBackground() instanceof RippleDrawable));
                }
                assertTrue(!(activity.findViewById(R.id.drawer_timer_id).getBackground() instanceof RippleDrawable));
                assertTrue(!(activity.findViewById(R.id.drawer_settings_id).getBackground() instanceof RippleDrawable));
                if (Build.VERSION.SDK_INT >= 26) {
                    assertNotNull(activity.findViewById(R.id.nav_button_settings).getTooltipText());
                    assertNotNull(activity.findViewById(R.id.scramble_button_reset).getTooltipText());
                }
                tabs.getChildAt(2).performClick();
                assertTrue(tabs.getChildAt(2).isSelected());
                tabs.getChildAt(0).performClick();
                assertTrue(tabs.getChildAt(0).isSelected());
                assertEquals(((View) tabs.getParent()).getWidth(), tabs.getWidth());
                activity.findViewById(R.id.nav_button_settings).performClick();
                assertEquals(0, ((ViewPager) activity.findViewById(R.id.pager)).getCurrentItem());
                DrawerLayout drawer = activity.findViewById(R.id.root);
                drawer.openDrawer(Gravity.START, false);
                assertTrue(tabs.getChildAt(0).isSelected());
                assertEquals(drawer.getWidth(), activity.findViewById(R.id.navigation).getWidth());
                View links = (View) activity.findViewById(R.id.drawer_timer_id).getParent();
                View linkViewport = (View) links.getParent();
                assertEquals(linkViewport.getHeight() / 2f, links.getY() + links.getHeight() / 2f, 1f);
                activity.findViewById(R.id.drawer_close_button).performClick();
                drawer.closeDrawer(Gravity.START, false);
                assertTrue(tabs.getChildAt(0).isSelected());
            });
        }
    }

    @Test
    public void everyThemeProvidesReadableSurfaceAndSelectionColors() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(
                    activity -> {
                        for (var theme : ThemeUtils.getAllThemes()) {
                            var themed =
                                    new android.view.ContextThemeWrapper(
                                            activity, theme.getResId());
                            NavigationColors colors = new NavigationColors(themed);
                            assertTrue(
                                    theme.getName(),
                                    ColorUtils.calculateContrast(colors.foreground, colors.surface)
                                            >= 4.5);
                            assertTrue(
                                    theme.getName(),
                                    ColorUtils.calculateContrast(colors.onAccent, colors.accent)
                                            >= 4.5);
                        }
                    });
        }
    }

    @Test
    public void lightThemeWithTranslucentTextInflatesNavigation() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(
                    activity -> {
                        android.view.ContextThemeWrapper white =
                                new android.view.ContextThemeWrapper(activity, R.style.WhiteTheme);
                        com.aricneto.twistytimer.layout.TimerTabLayout tabs =
                                new com.aricneto.twistytimer.layout.TimerTabLayout(white, null);
                        assertEquals(3, tabs.getChildCount());
                        assertTrue(tabs.getChildAt(0).isSelected());
                        tabs.select(2, false);
                        assertTrue(tabs.getChildAt(2).isSelected());
                    });
        }
    }

    @Test
    public void blurSurvivesStackedDialogsUntilTheLastExit() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            TimerDialog[] dialogs = new TimerDialog[2];
            screen.onActivity(
                    activity -> {
                        dialogs[0] = new TimerDialog(activity).content("First");
                        dialogs[1] = new TimerDialog(activity).content("Second");
                        dialogs[0].show();
                        dialogs[1].show();
                    });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(
                    activity -> {
                        View scene = activity.findViewById(android.R.id.content);
                        assertTrue(dialogs[0].getWindow().getDecorView().isAttachedToWindow());
                        assertTrue(dialogs[1].getWindow().getDecorView().isAttachedToWindow());
                        dialogs[1].dismiss();
                        assertNotNull(scene.getTag(R.id.dialog_depth));
                        dialogs[0].dismiss();
                        assertNotNull(scene.getTag(R.id.dialog_depth));
                    });
            AtomicBoolean restored = new AtomicBoolean();
            long timeout = SystemClock.uptimeMillis() + 3000;
            do {
                screen.onActivity(
                        activity ->
                                restored.set(
                                        activity.findViewById(android.R.id.content)
                                                        .getTag(R.id.dialog_depth)
                                                == null));
                if (restored.get()) return;
                SystemClock.sleep(32);
            } while (SystemClock.uptimeMillis() < timeout);
            assertTrue("Blur stayed on after the final exit", restored.get());
        }
    }

    @Test
    public void puzzlePickerKeepsTheTimerStationary() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> activity.findViewById(R.id.puzzleSpinner).performClick());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(activity -> {
                for (androidx.fragment.app.Fragment fragment : activity.getSupportFragmentManager().getFragments()) {
                    if (fragment instanceof DialogFragment picker) {
                        View scene = activity.findViewById(android.R.id.content);
                        assertEquals(1f, scene.getScaleX(), 0f);
                        assertEquals(1f, scene.getScaleY(), 0f);
                        assertEquals(0f, scene.getRotationX(), 0f);
                        View panel = picker.requireView();
                        float density = panel.getResources().getDisplayMetrics().density;
                        int width = Math.round(280 * density);
                        int height = Math.round(220 * density);
                        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST));
                        panel.layout(0, 0, panel.getMeasuredWidth(), panel.getMeasuredHeight());
                        View title = panel.findViewById(R.id.title);
                        View grid = panel.findViewById(R.id.list);
                        View practice = panel.findViewById(R.id.practice_events);
                        assertTrue(title.getBottom() <= grid.getTop());
                        assertTrue(grid.getHeight() > 0);
                        assertTrue(grid.getBottom() <= practice.getTop());
                        assertTrue(practice.getBottom() <= panel.getHeight());
                        assertTrue(practice.isClickable());
                        picker.dismissNow();
                        return;
                    }
                }
                throw new AssertionError("Puzzle picker did not open");
            });
            waitForScale(screen, android.R.id.content, 1f);
        }
    }

    @Test
    public void scrambleSheetRecedesAndRestoresTheTimer() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                com.aricneto.twistytimer.fragment.dialog.BottomSheetDetailDialog sheet =
                        com.aricneto.twistytimer.fragment.dialog.BottomSheetDetailDialog.newInstance();
                sheet.setDetailText("R U R' U'");
                sheet.setDetailTextSize(1);
                sheet.showNow(activity.getSupportFragmentManager(), "tilt_test");
            });
            verifySheetEntrance(screen);
            screen.onActivity(
                    activity -> {
                        DialogFragment sheet =
                                (DialogFragment)
                                        activity.getSupportFragmentManager()
                                                .findFragmentByTag("tilt_test");
                        sheet.dismissNow();
                    });
            waitForScale(screen, R.id.root, 1f);
        }
    }

    private void verifySheetEntrance(ActivityScenario<MainActivity> screen) {
        AtomicBoolean settled = new AtomicBoolean();
        long deadline = SystemClock.uptimeMillis() + 4500;
        do {
            screen.onActivity(
                    activity -> {
                        DialogFragment sheet =
                                (DialogFragment)
                                        activity.getSupportFragmentManager()
                                                .findFragmentByTag("tilt_test");
                        View panel =
                                sheet.requireDialog()
                                        .findViewById(
                                                com.google.android.material.R.id
                                                        .design_bottom_sheet);
                        if (!panel.isLaidOut()) return;

                        View decor = sheet.requireDialog().getWindow().getDecorView();
                        int[] panelLocation = new int[2];
                        int[] windowLocation = new int[2];
                        panel.getLocationInWindow(panelLocation);
                        decor.getLocationInWindow(windowLocation);
                        float distance =
                                decor.getHeight()
                                        + windowLocation[1]
                                        - panelLocation[1]
                                        + panel.getTranslationY();
                        float panelProgress = 1f - panel.getTranslationY() / distance;
                        View background = activity.findViewById(R.id.root);
                        float backgroundProgress = (1f - background.getScaleX()) / 0.08f;

                        // Allow a frame of timing and position rounding across the two windows.
                        if (backgroundProgress > 0.02f || panel.getTranslationY() > 0f) {
                            assertEquals(
                                    "Panel and background opening progress",
                                    backgroundProgress,
                                    panelProgress,
                                    0.18f);
                        }
                        assertEquals(0f, background.getRotationX(), 0f);
                        settled.set(backgroundProgress >= 0.99f && panel.getTranslationY() == 0f);
                    });
            if (settled.get()) return;
            SystemClock.sleep(16);
        } while (SystemClock.uptimeMillis() < deadline);
        assertTrue("Sheet entrance did not settle", settled.get());
    }

    private void waitForScale(ActivityScenario<MainActivity> screen, int id, float target) {
        AtomicBoolean settled = new AtomicBoolean();
        long deadline = SystemClock.uptimeMillis() + 4500;
        do {
            screen.onActivity(activity ->
                    settled.set(Math.abs(activity.findViewById(id).getScaleX() - target) < 0.002f
                            && activity.findViewById(id).getRotationX() == 0f));
            if (settled.get()) return;
            SystemClock.sleep(32);
        } while (SystemClock.uptimeMillis() < deadline);
        assertTrue("Background scale did not settle at " + target, settled.get());
    }

    @Test
    public void drawerGroupsExpandIndependentlyAndReverseDuringAnimation() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                DrawerLayout drawer = activity.findViewById(R.id.root);
                drawer.openDrawer(Gravity.START, false);
                activity.findViewById(R.id.drawer_trainer_group).performClick();
                activity.findViewById(R.id.drawer_algorithm_group).performClick();
            });
            checkGroups(screen, true, true);
            screen.onActivity(activity -> {
                View trainer = activity.findViewById(R.id.drawer_trainer_group);
                trainer.performClick();
                trainer.performClick();
                activity.findViewById(R.id.drawer_algorithm_group).performClick();
            });
            checkGroups(screen, true, false);
            screen.onActivity(activity -> activity.findViewById(R.id.drawer_trainer_group).performClick());
            checkGroups(screen, false, false);
        }
    }

    private boolean atRest(View group, boolean open) {
        return open ? group.isShown() && group.getHeight() > 0
                && group.getLayoutParams().height == ViewGroup.LayoutParams.WRAP_CONTENT
                : group.getVisibility() == View.GONE;
    }

    private void checkGroups(ActivityScenario<MainActivity> screen, boolean trainer, boolean algorithms) {
        // Wait for the animated height to settle, including devices with slower animation scales.
        long deadline = SystemClock.uptimeMillis() + 4000;
        AtomicBoolean settled = new AtomicBoolean();
        do {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screen.onActivity(activity -> settled.set(
                    atRest(activity.findViewById(R.id.trainer_items), trainer)
                            && atRest(activity.findViewById(R.id.algorithms_items), algorithms)));
            if (settled.get()) break;
            SystemClock.sleep(32);
        } while (SystemClock.uptimeMillis() < deadline);
        assertTrue("Drawer rows did not settle", settled.get());
        screen.onActivity(activity -> {
            for (int id : new int[]{R.id.drawer_trainer_oll_id, R.id.drawer_trainer_pll_id}) {
                assertEquals(trainer, activity.findViewById(id).isShown());
            }
            for (int id : new int[]{R.id.drawer_oll_id, R.id.drawer_pll_id}) {
                assertEquals(algorithms, activity.findViewById(id).isShown());
            }
            assertTrue(activity.findViewById(R.id.drawer_settings_id).isShown());
        });
    }
}
