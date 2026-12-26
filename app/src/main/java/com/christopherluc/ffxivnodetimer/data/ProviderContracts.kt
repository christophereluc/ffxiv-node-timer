package com.christopherluc.ffxivnodetimer.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.BaseColumns
import androidx.core.net.toUri

object ProviderContracts {

  const val CONTENT_AUTHORITY = "com.christopherluc.ffxivnodetimer"
  @JvmField val BASE_CONTENT_URI: Uri = "content://$CONTENT_AUTHORITY".toUri()
  const val PATH_ITEM = "item"

  object ItemEntry : BaseColumns {

    @Suppress("ConstPropertyName", "ktlint:standard:property-naming")
    const val _ID = BaseColumns._ID

    @JvmField val CONTENT_URI: Uri = BASE_CONTENT_URI.buildUpon().appendPath(PATH_ITEM).build()

    const val CONTENT_TYPE = "${ContentResolver.CURSOR_DIR_BASE_TYPE}/$CONTENT_AUTHORITY/$PATH_ITEM"

    // Table name
    const val TABLE_NAME = "item"

    const val COLUMN_TIME = "time"
    const val COLUMN_NAME = "name"
    const val COLUMN_SLOT = "slot"
    const val COLUMN_ZONE = "zone"
    const val COLUMN_COORDINATES = "coordinates"
    const val COLUMN_TIMER_ENABLED = "timeron"
  }
}
