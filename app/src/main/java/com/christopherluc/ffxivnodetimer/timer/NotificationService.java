package com.christopherluc.ffxivnodetimer.timer;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.christopherluc.ffxivnodetimer.Constants;
import com.christopherluc.ffxivnodetimer.R;
import com.christopherluc.ffxivnodetimer.activity.ItemListActivity;
import com.christopherluc.ffxivnodetimer.data.ProviderContracts;
import com.christopherluc.ffxivnodetimer.model.NodeItem;
import com.christopherluc.ffxivnodetimer.util.Util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NotificationService extends Service {

    private static final String CHANNEL_ID = "node_timer_channel";

    //Database items
    static final int COL_ID = 0;
    static final int COL_NAME = 1;
    static final int COL_ZONE = 2;
    static final int COL_COORD = 3;
    static final int COL_TIME = 4;

    private static final String[] ITEM_COLUMNS = {
        ProviderContracts.ItemEntry.TABLE_NAME + "." + ProviderContracts.ItemEntry._ID,
        ProviderContracts.ItemEntry.COLUMN_NAME,
        ProviderContracts.ItemEntry.COLUMN_ZONE,
        ProviderContracts.ItemEntry.COLUMN_COORDINATES,
        ProviderContracts.ItemEntry.COLUMN_TIME
    };

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        executor.execute(() -> {
            try {
                handleIntent(intent);
            } finally {
                stopSelf(startId);
            }
        });
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    private void handleIntent(@Nullable Intent intent) {

        if (intent != null) {
            int id = intent.getIntExtra(Constants.NODE_ID, -1);

            if (id > -1) {
                Cursor cursor = getContentResolver().query(ProviderContracts.ItemEntry.CONTENT_URI, ITEM_COLUMNS, ProviderContracts.ItemEntry._ID + " = ?", new String[]{String.valueOf(id)}, null);
                if (cursor != null) {
                    if (cursor.getCount() > 0) {
                        cursor.moveToFirst();
                        NodeItem nodeItem = createNodeFromCursor(cursor);
                        displayNotification(nodeItem);
                        restartTimer(nodeItem);
                    }
                    cursor.close();
                }
            }
        }
    }


    private void displayNotification(NodeItem item) {
        NotificationManager mNotificationManager =
            (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (mNotificationManager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.app_name),
                NotificationManager.IMPORTANCE_DEFAULT
            );
            mNotificationManager.createNotificationChannel(channel);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationCompat.Builder mBuilder =
            new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm_white)
                .setContentTitle(getString(R.string.title, item.name))
                .setContentText(getString(R.string.message, item.getFormattedZoneCoord()));
        Intent resultIntent = new Intent(this, ItemListActivity.class);
        PendingIntent resultPendingIntent = PendingIntent.getActivity(this, (int) System.currentTimeMillis(), resultIntent, PendingIntent.FLAG_IMMUTABLE);
        mBuilder.setContentIntent(resultPendingIntent);
        mNotificationManager.notify(item.id, mBuilder.build());
    }

    private NodeItem createNodeFromCursor(Cursor c) {
        NodeItem nodeItem = new NodeItem();
        nodeItem.coord = c.getString(COL_COORD);
        nodeItem.id = c.getInt(COL_ID);
        nodeItem.name = c.getString(COL_NAME);
        nodeItem.zone = c.getString(COL_ZONE);
        nodeItem.time = c.getString(COL_TIME);

        return nodeItem;
    }

    private void restartTimer(NodeItem item) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent newIntent = new Intent(this, NotificationService.class);
        newIntent.putExtra(Constants.NODE_ID, item.id);
        PendingIntent pendingIntent = PendingIntent.getService(this, item.id, newIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        long alarm = Util.getNextRealTimeInMillis(item.time);
        Util.scheduleAlarm(alarmManager, alarm, pendingIntent);
    }
}
