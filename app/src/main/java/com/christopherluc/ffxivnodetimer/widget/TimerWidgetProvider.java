package com.christopherluc.ffxivnodetimer.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;

import com.christopherluc.ffxivnodetimer.R;
import com.christopherluc.ffxivnodetimer.activity.ItemListActivity;

public class TimerWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            // construct the RemoteViews object
            RemoteViews remoteViews = new RemoteViews(context.getPackageName(), R.layout.widget_timer_list);
            // set up the collection
            setRemoteAdapter(context, remoteViews);

            Intent startActivityIntent = new Intent(context, ItemListActivity.class);
            PendingIntent startActivityPendingIntent = PendingIntent.getActivity(context, 0, startActivityIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            remoteViews.setPendingIntentTemplate(R.id.widget_list, startActivityPendingIntent);

            // instruct the widget manager to update the widget
            appWidgetManager.updateAppWidget(appWidgetId, remoteViews);
        }
    }

    @SuppressWarnings("deprecation")
    private void setRemoteAdapter(Context context, @NonNull final RemoteViews views) {
        Intent intent = new Intent(context, TimerWidgetRemoteViewsServices.class);
        views.setRemoteAdapter(R.id.widget_list, intent);
    }
}
