package com.aricneto.twistytimer.activity;

import com.aricneto.twistify.R;

import android.os.SystemClock;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.View;

import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceFragmentCompat;
import androidx.viewpager.widget.ViewPager;

import java.util.concurrent.atomic.AtomicBoolean;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class NavigationTest {
    @Test
    public void settingsInflatesWithStatisticsPreferences() {
        try (ActivityScenario<SettingsActivity> screen = ActivityScenario.launch(SettingsActivity.class)) {
            screen.onActivity(activity -> {
                activity.getSupportFragmentManager().executePendingTransactions();
                PreferenceFragmentCompat fragment = (PreferenceFragmentCompat)
                        activity.getSupportFragmentManager().findFragmentById(R.id.main_activity_container);
                assertNotNull(fragment);
                assertNotNull(fragment.findPreference(activity.getString(R.string.pk_stat_trim_size)));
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
