package com.christopherluc.ffxivnodetimer.activity;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.DialogFragment;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.christopherluc.ffxivnodetimer.Constants;
import com.christopherluc.ffxivnodetimer.R;
import com.christopherluc.ffxivnodetimer.data.AsyncQueryHandlerWithCallback;
import com.christopherluc.ffxivnodetimer.data.ProviderContracts;
import com.christopherluc.ffxivnodetimer.databinding.ActivityItemListBinding;
import com.christopherluc.ffxivnodetimer.databinding.CardNodeItemBinding;
import com.christopherluc.ffxivnodetimer.model.NodeItem;
import com.christopherluc.ffxivnodetimer.timer.NotificationService;
import com.christopherluc.ffxivnodetimer.util.Util;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Timer;
import java.util.TimerTask;

public class ItemListActivity extends AppCompatActivity implements AsyncQueryHandlerWithCallback.QueryCallback, AlarmDialogFragment.DialogListener, LoaderManager.LoaderCallbacks<Cursor> {

    //Database items
    static final int COL_ID = 0;
    static final int COL_TIME = 1;
    static final int COL_NAME = 2;
    static final int COL_SLOT = 3;
    static final int COL_ZONE = 4;
    static final int COL_COORD = 5;
    static final int COL_ENABLED = 6;

    private static final String[] ITEM_COLUMNS = {
        ProviderContracts.ItemEntry.TABLE_NAME + "." + ProviderContracts.ItemEntry._ID,
        ProviderContracts.ItemEntry.COLUMN_TIME,
        ProviderContracts.ItemEntry.COLUMN_NAME,
        ProviderContracts.ItemEntry.COLUMN_SLOT,
        ProviderContracts.ItemEntry.COLUMN_ZONE,
        ProviderContracts.ItemEntry.COLUMN_COORDINATES,
        ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED
    };
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<Intent> mTimerListLauncher;
    //Firebase Analytics object
    private FirebaseAnalytics mFirebaseAnalytics;
    //Data binding binder
    private ActivityItemListBinding mBinding;
    private RecyclerViewAdapter mAdapter;
    //Timer task to call function to update textview
    private Timer mTimer;
    //Date formatter for when date is displayed
    private SimpleDateFormat simpleDateFormat;
    //Runnable that updates the textview on the UI thread
    private final Runnable updateTextRunnable = new Runnable() {
        @Override
        public void run() {
            StringBuilder stringBuilder = new StringBuilder(getString(R.string.current_time)).append(" ").append(simpleDateFormat.format(Util.getEorzeanTime()));
            mBinding.timeText.setText(stringBuilder);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Obtain the FirebaseAnalytics instance
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        mBinding = DataBindingUtil.setContentView(this, R.layout.activity_item_list);
        configureUi();
        setSupportActionBar(mBinding.toolbar);

        mTimerListLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Constants.RESULT_DELETED) {
                    LoaderManager.getInstance(this).restartLoader(0, null, this);
                }
            }
        );

        LoaderManager.getInstance(this).initLoader(0, null, this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        configureTimer();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mTimer != null) {
            mTimer.cancel();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        LoaderManager.getInstance(this).destroyLoader(0);
    }

    /**
     * Exclude configure timer from this.  We want that only running during onstart through onstop
     */
    private void configureUi() {
        configureAd();
        configureRecyclerView();
    }

    //Configures Ads
    private void configureAd() {
        AdView adView = findViewById(R.id.adView);
        if (adView != null) {
            MobileAds.initialize(getApplicationContext());

            AdRequest adRequest = new AdRequest.Builder().build();
            adView.loadAd(adRequest);
        }
    }

    //Configures the recyclerview
    private void configureRecyclerView() {
        mAdapter = new RecyclerViewAdapter();
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, getResources().getInteger(R.integer.grid_items), LinearLayoutManager.VERTICAL, false);
        mBinding.recyclerview.setLayoutManager(gridLayoutManager);
        mBinding.recyclerview.setAdapter(mAdapter);
        mBinding.recyclerview.setNestedScrollingEnabled(false);
    }

    //Configures Eorzean Timer text view
    //Should only run onstart through onstop (we don't need to update the ui when its stopped)
    private void configureTimer() {
        simpleDateFormat = new SimpleDateFormat("hh:mm aa", Locale.US);
        simpleDateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        mTimer = new Timer();
        mTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                updateTime();
            }
        }, 0, 1000);
    }

    //Called by the timer task
    private void updateTime() {
        mHandler.post(updateTextRunnable);
    }

    public void onFabClicked(View v) {
        mTimerListLauncher.launch(new Intent(this, TimerListActivity.class));
    }

    @Override
    public void onInsertComplete(boolean successful) {

    }

    @Override
    public void onDeleteComplete(boolean successful) {

    }

    @Override
    public void onQueryComplete(Cursor cursor) {

    }

    @Override
    public void onUpdateComplete(int id) {

    }

    @Override
    public void onInsertClicked(int id) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent newIntent = new Intent(this, NotificationService.class);
        newIntent.putExtra(Constants.NODE_ID, id);
        PendingIntent pendingIntent = PendingIntent.getService(this, id, newIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NodeItem item = mAdapter.getItemById(id);
        if (item == null) {
            return;
        }
        long alarm = Util.getNextRealTimeInMillis(item.time);
        Util.scheduleAlarm(alarmManager, alarm, pendingIntent);

        Uri uri = ProviderContracts.ItemEntry.CONTENT_URI;
        ContentValues values = new ContentValues();
        values.put(ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED, 1);
        new AsyncQueryHandlerWithCallback(getContentResolver(), this).startUpdate(id, null, uri, values, ProviderContracts.ItemEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    @Override
    public void onRemoveTimerClicked(int id) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent newIntent = new Intent(this, NotificationService.class);
        newIntent.putExtra(Constants.NODE_ID, id);

        PendingIntent pendingIntent = PendingIntent.getService(this, id, newIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }

        Uri uri = ProviderContracts.ItemEntry.CONTENT_URI;
        ContentValues values = new ContentValues();
        values.put(ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED, 0);
        new AsyncQueryHandlerWithCallback(getContentResolver(), this).startUpdate(0, null, uri, values, ProviderContracts.ItemEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    @NonNull
    @Override
    public Loader<Cursor> onCreateLoader(int i, @Nullable Bundle bundle) {
        return new CursorLoader(this,
            ProviderContracts.ItemEntry.CONTENT_URI,
            ITEM_COLUMNS,
            null,
            null,
            ProviderContracts.ItemEntry.COLUMN_TIME + " ASC");
    }

    @Override
    public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor cursor) {
        mAdapter.setData(cursor);
    }

    @Override
    public void onLoaderReset(@NonNull Loader<Cursor> loader) {
        mAdapter.setData(null);
    }


    protected class RecyclerViewAdapter extends RecyclerView.Adapter<RecyclerViewAdapter.ViewHolder> {

        private List<NodeItem> mData = Collections.emptyList();

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.card_node_item, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            NodeItem item = mData.get(position);
            if (holder.cardItemBinding != null) {
                holder.cardItemBinding.setItem(item);
            }
        }

        public NodeItem getItemById(int id) {
            for (NodeItem item : mData) {
                if (item.id == id) {
                    return item;
                }
            }
            return null;
        }

        @Override
        public int getItemCount() {
            return mData.size();
        }

        public void setData(Cursor cursor) {
            List<NodeItem> newData = new ArrayList<>();
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    newData.add(getNodeFromCursor(cursor));
                } while (cursor.moveToNext());
            }
            DiffUtil.DiffResult diffResult = Util.calculateNodeDiff(mData, newData);
            mData = newData;
            diffResult.dispatchUpdatesTo(this);
        }

        private NodeItem getNodeFromCursor(Cursor data) {
            return new NodeItem(data.getInt(COL_ID),
                data.getString(COL_TIME),
                data.getString(COL_NAME),
                data.getInt(COL_SLOT),
                data.getString(COL_ZONE),
                data.getString(COL_COORD),
                data.getInt(COL_ENABLED) == 1);
        }

        protected class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {

            protected CardNodeItemBinding cardItemBinding;

            public ViewHolder(View itemView) {
                super(itemView);
                cardItemBinding = DataBindingUtil.bind(itemView);
                itemView.setOnClickListener(this);
            }

            @Override
            public void onClick(View view) {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                DialogFragment newFragment = new AlarmDialogFragment();
                NodeItem currentNode = mData.get(position);
                Bundle bundle = new Bundle();
                bundle.putParcelable(Constants.NODE, currentNode);
                newFragment.setArguments(bundle);
                newFragment.show(getSupportFragmentManager(), "alarm");
                // Log which item was selected in Firebase Analytics
                Bundle params = new Bundle();
                params.putString(FirebaseAnalytics.Param.ITEM_ID, currentNode.name);
                mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT, params);
                mFirebaseAnalytics.logEvent("test_event", params);
            }
        }
    }
}
