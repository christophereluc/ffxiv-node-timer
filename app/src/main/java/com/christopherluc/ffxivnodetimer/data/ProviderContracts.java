package com.christopherluc.ffxivnodetimer.data;

import android.content.ContentResolver;
import android.net.Uri;
import android.provider.BaseColumns;

public class ProviderContracts {

    public static final String CONTENT_AUTHORITY = "com.christopherluc.ffxivnodetimer";
    public static final Uri BASE_CONTENT_URI = Uri.parse("content://" + CONTENT_AUTHORITY);
    public static final String PATH_ITEM = "item";

    public static final class ItemEntry implements BaseColumns {

        public static final Uri CONTENT_URI =
                BASE_CONTENT_URI.buildUpon().appendPath(PATH_ITEM).build();

        public static final String CONTENT_TYPE =
                ContentResolver.CURSOR_DIR_BASE_TYPE + "/" + CONTENT_AUTHORITY + "/" + PATH_ITEM;

        // Table name
        public static final String TABLE_NAME = "item";


        public static final String COLUMN_TIME = "time";
        public static final String COLUMN_NAME = "name";
        public static final String COLUMN_SLOT = "slot";
        public static final String COLUMN_ZONE = "zone";
        public static final String COLUMN_COORDINATES = "coordinates";
        public static final String COLUMN_TIMER_ENABLED = "timeron";
    }

}
