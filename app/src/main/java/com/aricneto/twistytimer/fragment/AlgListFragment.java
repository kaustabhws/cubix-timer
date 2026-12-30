package com.aricneto.twistytimer.fragment;


import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.aricneto.twistify.R;
import com.aricneto.twistytimer.activity.MainActivity;
import com.aricneto.twistytimer.adapter.AlgCursorAdapter;
import com.aricneto.twistytimer.database.AlgTaskLoader;
import com.aricneto.twistytimer.utils.TTIntent.TTFragmentBroadcastReceiver;
import com.aricneto.twistytimer.utils.ThemeUtils;

import androidx.loader.app.LoaderManager;
import androidx.loader.content.Loader;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import static com.aricneto.twistytimer.utils.TTIntent.ACTION_ALGS_MODIFIED;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_CHANGED_CATEGORY;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_CHANGED_THEME;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_SELECTION_MODE_OFF;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_SELECTION_MODE_ON;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIMER_STARTED;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIMER_STOPPED;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIME_SELECTED;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TIME_UNSELECTED;
import static com.aricneto.twistytimer.utils.TTIntent.ACTION_TOOLBAR_RESTORED;
import static com.aricneto.twistytimer.utils.TTIntent.CATEGORY_ALG_DATA_CHANGES;
import static com.aricneto.twistytimer.utils.TTIntent.CATEGORY_UI_INTERACTIONS;
import static com.aricneto.twistytimer.utils.TTIntent.broadcast;
import static com.aricneto.twistytimer.utils.TTIntent.registerReceiver;
import static com.aricneto.twistytimer.utils.TTIntent.unregisterReceiver;

public class AlgListFragment extends BaseFragment implements LoaderManager.LoaderCallbacks<Cursor> {

    private static final String KEY_SUBSET = "subset";

    LinearLayout rootLayout;

    View spinnerIcon;

    TextView titleView;

    TextView subtitleView;

    View button1;

    View button2;

    View buttonSettings;

    RecyclerView recyclerView;

    private String currentSubset;
    private AlgCursorAdapter algCursorAdapter;
    // Receives broadcasts about changes to the algorithm data.
    private TTFragmentBroadcastReceiver mAlgDataChangedReceiver
            = new TTFragmentBroadcastReceiver(this, CATEGORY_ALG_DATA_CHANGES) {
        @Override
        public void onReceiveWhileAdded(Context context, Intent intent) {
            switch (intent.getAction()) {
                case ACTION_ALGS_MODIFIED:
                    reloadList();
                    break;
            }
        }
    };

    // Receives broadcasts about changes to the time user interface.
    private TTFragmentBroadcastReceiver mUIInteractionReceiver
            = new TTFragmentBroadcastReceiver(this, CATEGORY_UI_INTERACTIONS) {
        @Override
        public void onReceiveWhileAdded(Context context, Intent intent) {
            switch (intent.getAction()) {
                case ACTION_CHANGED_THEME:
                    try {
                        // If the theme has been changed, then the activity will need to be recreated. The
                        // theme can only be applied properly during the inflation of the layouts, so it has
                        // to go back to "Activity.updateLocale()" to do that.
                        ((MainActivity) getActivity()).onRecreateRequired();
                    } catch (Exception e) {}
                    break;
            }
        }
    };


    public AlgListFragment() {
        // Required empty public constructor
    }

    public static AlgListFragment newInstance(String subset) {
        AlgListFragment fragment = new AlgListFragment();
        Bundle args = new Bundle();
        args.putString(KEY_SUBSET, subset);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentSubset = getArguments().getString(KEY_SUBSET);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_alg_list, container, false);
        this.rootLayout = rootView.findViewById(R.id.root);
        this.spinnerIcon = rootView.findViewById(R.id.spinnerIcon);
        this.titleView = rootView.findViewById(R.id.puzzleName);
        this.subtitleView = rootView.findViewById(R.id.puzzleCategory);
        this.button1 = rootView.findViewById(R.id.nav_button_history);
        this.button2 = rootView.findViewById(R.id.nav_button_category);
        this.buttonSettings = rootView.findViewById(R.id.nav_button_settings);
        this.recyclerView = rootView.findViewById(R.id.list);


        titleView.setText(R.string.title_algorithms);
        subtitleView.setText(currentSubset);

        spinnerIcon.setVisibility(View.GONE);
        button1.setVisibility(View.GONE);
        button2.setVisibility(View.VISIBLE);
        button2.setContentDescription("Hide learned algorithms");
        button2.setOnClickListener(v -> {
            String key = "hideLearned." + currentSubset;
            var prefs = com.aricneto.twistytimer.utils.Prefs.getPrefs();
            prefs.edit().putBoolean(key, !prefs.getBoolean(key, false)).apply();
            getLoaderManager().restartLoader(MainActivity.ALG_LIST_LOADER_ID, null, this);
        });
        buttonSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getMainActivity().openDrawer();
            }
        });

        setupRecyclerView();

        getLoaderManager().initLoader(MainActivity.ALG_LIST_LOADER_ID, null, this);

        // Register a receiver to update if something has changed
        registerReceiver(mAlgDataChangedReceiver);
        registerReceiver(mUIInteractionReceiver);

        return rootView;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        rootLayout = null;
        spinnerIcon = null;
        titleView = null;
        subtitleView = null;
        button1 = null;
        button2 = null;
        buttonSettings = null;
        recyclerView = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // To fix memory leaks
        unregisterReceiver(mAlgDataChangedReceiver);
        unregisterReceiver(mUIInteractionReceiver);
        getLoaderManager().destroyLoader(MainActivity.ALG_LIST_LOADER_ID);
    }

    public void reloadList() {
        getLoaderManager().restartLoader(MainActivity.ALG_LIST_LOADER_ID, null, this);
    }

    @Override
    public Loader<Cursor> onCreateLoader(int i, Bundle bundle) {
        return new AlgTaskLoader(currentSubset);
    }

    @Override
    public void onLoadFinished(Loader<Cursor> cursorLoader, Cursor cursor) {
        if (cursor != null && com.aricneto.twistytimer.utils.Prefs.getPrefs()
                .getBoolean("hideLearned." + currentSubset, false)) {
            android.database.MatrixCursor filtered = new android.database.MatrixCursor(cursor.getColumnNames());
            cursor.moveToPosition(-1);
            while (cursor.moveToNext()) {
                if (cursor.getInt(5) < 100) filtered.addRow(new Object[]{cursor.getLong(0),
                        cursor.getString(1), cursor.getString(2), cursor.getString(3),
                        cursor.getString(4), cursor.getInt(5)});
            }
            cursor = filtered;
        }
        algCursorAdapter.swapCursor(cursor);
        recyclerView.getAdapter().notifyDataSetChanged();
    }

    @Override
    public void onLoaderReset(Loader<Cursor> cursorLoader) {
        algCursorAdapter.swapCursor(null);
    }

    private void setupRecyclerView() {
        Activity parentActivity = getActivity();

        algCursorAdapter = new AlgCursorAdapter(getActivity(), null, this);

        // Set different managers to support different orientations
        StaggeredGridLayoutManager gridLayoutManagerHorizontal =
                new StaggeredGridLayoutManager(4, StaggeredGridLayoutManager.VERTICAL);
        StaggeredGridLayoutManager gridLayoutManagerVertical =
                new StaggeredGridLayoutManager(3, StaggeredGridLayoutManager.VERTICAL);

        // Adapt to orientation
        if (parentActivity.getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT)
            recyclerView.setLayoutManager(gridLayoutManagerVertical);
        else
            recyclerView.setLayoutManager(gridLayoutManagerHorizontal);

        recyclerView.setAdapter(algCursorAdapter);
    }
}
