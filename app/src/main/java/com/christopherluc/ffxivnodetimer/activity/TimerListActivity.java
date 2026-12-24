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
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.DataBindingUtil;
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
import com.christopherluc.ffxivnodetimer.databinding.ActivitySetTimersBinding;
import com.christopherluc.ffxivnodetimer.databinding.CardTimerItemBinding;
import com.christopherluc.ffxivnodetimer.model.NodeItem;
import com.christopherluc.ffxivnodetimer.timer.NotificationService;
import com.christopherluc.ffxivnodetimer.util.Util;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Timer;
import java.util.TimerTask;

public class TimerListActivity extends AppCompatActivity implements LoaderManager.LoaderCallbacks<Cursor> {

    //Database items
    static final int COL_ID = 0;
    static final int COL_TIME = 1;
    static final int COL_NAME = 2;
    static final int COL_ZONE = 3;
    static final int COL_COORD = 4;

    private static final String[] ITEM_COLUMNS = {
            ProviderContracts.ItemEntry.TABLE_NAME + "." + ProviderContracts.ItemEntry._ID,
            ProviderContracts.ItemEntry.COLUMN_TIME,
            ProviderContracts.ItemEntry.COLUMN_NAME,
            ProviderContracts.ItemEntry.COLUMN_ZONE,
            ProviderContracts.ItemEntry.COLUMN_COORDINATES
    };
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private TimerViewAdapter mAdapter;
    //Data binding binder
    private ActivitySetTimersBinding mBinding;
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
        mBinding = DataBindingUtil.setContentView(this, R.layout.activity_set_timers);
        configureUi();
        setSupportActionBar(mBinding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        LoaderManager.getInstance(this).initLoader(0, null, this);

    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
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

    /**
     * Exclude configure timer from this.  We want that only running during onstart through onstop
     */
    private void configureUi() {
        configureAd();
        configureRecyclerView();
    }

    //Configures the recyclerview
    private void configureRecyclerView() {
        mAdapter = new TimerViewAdapter();
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, getResources().getInteger(R.integer.grid_items), LinearLayoutManager.VERTICAL, false);
        mBinding.recyclerview.setLayoutManager(gridLayoutManager);
        mBinding.recyclerview.setAdapter(mAdapter);
        mBinding.recyclerview.setNestedScrollingEnabled(false);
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

    @NonNull
    @Override
    public Loader<Cursor> onCreateLoader(int i, @Nullable Bundle bundle) {
        return new CursorLoader(this,
                ProviderContracts.ItemEntry.CONTENT_URI,
                ITEM_COLUMNS,
                ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED + " = ?",
                new String[]{"1"},
                ProviderContracts.ItemEntry.COLUMN_TIME + " ASC");
    }

    @Override
    public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor cursor) {
        if (cursor != null && cursor.getCount() > 0) {
            mAdapter.setData(cursor);
        } else {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setMessage(getString(R.string.no_timers))
                    .setPositiveButton(android.R.string.ok, (dialogInterface, i) -> finish())
                    .setOnDismissListener(dialogInterface -> finish()).show();
        }
    }

    @Override
    public void onLoaderReset(@NonNull Loader<Cursor> loader) {

    }

    protected class TimerViewAdapter extends RecyclerView.Adapter<TimerViewAdapter.ViewHolder> {

        private List<NodeItem> mData = Collections.emptyList();

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.card_timer_item, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            NodeItem item = mData.get(position);
            if (holder.cardItemBinding != null) {
                holder.cardItemBinding.setItem(item);
            }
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
            NodeItem nodeItem = new NodeItem();
            nodeItem.id = data.getInt(COL_ID);
            nodeItem.time = data.getString(COL_TIME);
            nodeItem.name = data.getString(COL_NAME);
            nodeItem.zone = data.getString(COL_ZONE);
            nodeItem.coord = data.getString(COL_COORD);
            return nodeItem;
        }

        protected class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener, AsyncQueryHandlerWithCallback.QueryCallback {

            protected CardTimerItemBinding cardItemBinding;

            public ViewHolder(View itemView) {
                super(itemView);
                cardItemBinding = DataBindingUtil.bind(itemView);
                itemView.setOnClickListener(this);
            }

            @Override
            public void onClick(View view) {
                final int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                final NodeItem item = mData.get(position);
                AlertDialog.Builder builder = new AlertDialog.Builder(TimerListActivity.this)
                        .setTitle(getString(R.string.caution))
                        .setMessage(getString(R.string.delete_item, item.name))
                        .setPositiveButton(android.R.string.ok, (dialogInterface, i) -> {
                            Uri uri = ProviderContracts.ItemEntry.CONTENT_URI;
                            ContentValues values = new ContentValues();
                            values.put(ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED, 0);
                            new AsyncQueryHandlerWithCallback(getContentResolver(), ViewHolder.this).startUpdate(0, null, uri, values, ProviderContracts.ItemEntry._ID + " = ?", new String[]{String.valueOf(item.id)});
                        })
                        .setNegativeButton(android.R.string.cancel, null);
                builder.create().show();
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
                AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

                Intent newIntent = new Intent(TimerListActivity.this, NotificationService.class);
                newIntent.putExtra(Constants.NODE_ID, id);

                PendingIntent pendingIntent = PendingIntent.getBroadcast(TimerListActivity.this, id, newIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if (alarmManager != null) {
                    alarmManager.cancel(pendingIntent);
                }
            }
        }
    }
}
