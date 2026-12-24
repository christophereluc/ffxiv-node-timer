package com.christopherluc.ffxivnodetimer.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Build;

import androidx.recyclerview.widget.DiffUtil;

import com.christopherluc.ffxivnodetimer.model.NodeItem;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TimeZone;

public final class Util {

    private static final SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm", Locale.US);
    private final static double TIME_MULITPLIER = 20.571428571428573;

    private Util() {

    }

    public static long getEorzeanTime() {
        Calendar calendar = Calendar.getInstance();
        long localTime = calendar.getTimeInMillis();
        return (long) (localTime * TIME_MULITPLIER);
    }

    /**
     * Returns the next UTC occurrence of the input time
     *
     * @param time Eorzean time in HH:mm format
     * @return UTC time in millis of next occurrence
     */
    public static long getNextRealTimeInMillis(String time) {
        //Since this can be time sensitive, instead of relying on the Calendar object and SDF
        //to parse items and do time manipulation, I decided to make assumptions on the time
        //since I will be the one inputting it into the database

        //Also times only pop on the hour, so minutes can be ignored
        if (time.length() > 5) {
            return -1;
        }
        long eorzeanTime = getEorzeanTime();
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeZone(TimeZone.getTimeZone("UTC"));
        calendar.setTimeInMillis(eorzeanTime);
        Calendar calendarCopy = Calendar.getInstance();
        calendarCopy.setTimeInMillis(eorzeanTime);
        calendarCopy.setTimeZone(TimeZone.getTimeZone("UTC"));

        calendarCopy.set(Calendar.HOUR_OF_DAY, Integer.parseInt(time.substring(0, 2)));
        calendarCopy.set(Calendar.MINUTE, 0);
        calendarCopy.set(Calendar.SECOND, 0);
        calendarCopy.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() >= calendarCopy.getTimeInMillis()) {
            calendarCopy.add(Calendar.DATE, 1);
        }

        return (long) (calendarCopy.getTimeInMillis() / TIME_MULITPLIER);
    }

    public static String convert24HourToAmPm(String input) {
        try {
            Date date = simpleDateFormat.parse(input);
            if (date == null) {
                return input;
            }
            return new SimpleDateFormat("hh:mm aa", Locale.US).format(date);
        } catch (ParseException e) {
            //Failed parsing so just return input
            return input;
        }
    }

    public static DiffUtil.DiffResult calculateNodeDiff(
            final List<NodeItem> oldList,
            final List<NodeItem> newList) {
        return DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldList.size();
            }

            @Override
            public int getNewListSize() {
                return newList.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldList.get(oldItemPosition).id == newList.get(newItemPosition).id;
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                NodeItem oldItem = oldList.get(oldItemPosition);
                NodeItem newItem = newList.get(newItemPosition);
                return oldItem.slot == newItem.slot
                        && oldItem.timerEnabled.get() == newItem.timerEnabled.get()
                        && Objects.equals(oldItem.time, newItem.time)
                        && Objects.equals(oldItem.name, newItem.name)
                        && Objects.equals(oldItem.zone, newItem.zone)
                        && Objects.equals(oldItem.coord, newItem.coord);
            }
        });
    }

    public static void scheduleAlarm(AlarmManager alarmManager, long triggerAtMillis, PendingIntent pendingIntent) {
        if (alarmManager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                return;
            } catch (SecurityException ignored) {
                // Fall back to an inexact alarm if exact alarm permission is not available.
            }
        }
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
    }
}
