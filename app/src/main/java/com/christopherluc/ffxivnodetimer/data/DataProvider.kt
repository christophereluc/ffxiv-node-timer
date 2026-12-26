package com.christopherluc.ffxivnodetimer.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.net.Uri

class DataProvider : ContentProvider() {

  companion object {
    internal const val ITEM = 100
    // The URI Matcher used by this content provider.
    private val uriMatcher: UriMatcher = buildUriMatcher()

    internal fun buildUriMatcher(): UriMatcher =
      UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(ProviderContracts.CONTENT_AUTHORITY, ProviderContracts.PATH_ITEM, ITEM)
      }
  }

  private lateinit var openHelper: DatabaseHelper

  override fun onCreate(): Boolean {
    openHelper = DatabaseHelper(context)
    return true
  }

  override fun getType(uri: Uri): String {
    // Use the Uri Matcher to determine what kind of URI this is.
    if (uriMatcher.match(uri) == ITEM) {
      return ProviderContracts.ItemEntry.CONTENT_TYPE
    }
    throw UnsupportedOperationException("Unknown uri: $uri")
  }

  override fun query(
    uri: Uri,
    projection: Array<String>?,
    selection: String?,
    selectionArgs: Array<String>?,
    sortOrder: String?,
  ): Cursor {
    val retCursor =
      if (uriMatcher.match(uri) == ITEM) {
        openHelper.readableDatabase.query(
          ProviderContracts.ItemEntry.TABLE_NAME,
          projection,
          selection,
          selectionArgs,
          null,
          null,
          sortOrder,
        )
      } else {
        throw UnsupportedOperationException("Unknown uri: $uri")
      }
    val currentContext = checkNotNull(context) { "Context is null!" }
    retCursor.setNotificationUri(currentContext.contentResolver, uri)
    return retCursor
  }

  override fun insert(uri: Uri, values: ContentValues?): Uri? {
    // Insert not required. Data is auto populated into content provider at install time
    return null
  }

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
    // Delete not supported
    return 0
  }

  override fun update(
    uri: Uri,
    values: ContentValues?,
    selection: String?,
    selectionArgs: Array<String>?,
  ): Int {
    val db = openHelper.writableDatabase
    val rowsUpdated =
      if (uriMatcher.match(uri) == ITEM) {
        db.update(ProviderContracts.ItemEntry.TABLE_NAME, values, selection, selectionArgs)
      } else {
        throw UnsupportedOperationException("Unknown uri: $uri")
      }
    if (rowsUpdated != 0) {
      val currentContext = checkNotNull(context) { "Context is null!" }
      currentContext.contentResolver.notifyChange(uri, null)
    }
    return rowsUpdated
  }

  override fun bulkInsert(uri: Uri, values: Array<ContentValues>): Int {
    // Insert not supported
    return -1
  }

  override fun shutdown() {
    if (::openHelper.isInitialized) {
      openHelper.close()
    }
    super.shutdown()
  }
}
