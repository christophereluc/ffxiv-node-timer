package com.christopherluc.ffxivnodetimer.data

import android.content.AsyncQueryHandler
import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import java.lang.ref.WeakReference

class AsyncQueryHandlerWithCallback(cr: ContentResolver, callback: QueryCallback) :
  AsyncQueryHandler(cr) {

  private val callbackRef = WeakReference(callback)

  override fun onDeleteComplete(token: Int, cookie: Any?, result: Int) {
    super.onDeleteComplete(token, cookie, result)
    callbackRef.get()?.onDeleteComplete(result > 0)
  }

  override fun onQueryComplete(token: Int, cookie: Any?, cursor: Cursor?) {
    super.onQueryComplete(token, cookie, cursor)
    callbackRef.get()?.onQueryComplete(cursor)
  }

  override fun onInsertComplete(token: Int, cookie: Any?, uri: Uri?) {
    super.onInsertComplete(token, cookie, uri)
    callbackRef.get()?.onInsertComplete(uri != null)
  }

  override fun onUpdateComplete(token: Int, cookie: Any?, result: Int) {
    super.onUpdateComplete(token, cookie, result)
    callbackRef.get()?.onUpdateComplete(token)
  }

  interface QueryCallback {
    fun onInsertComplete(successful: Boolean)

    fun onDeleteComplete(successful: Boolean)

    fun onQueryComplete(cursor: Cursor?)

    fun onUpdateComplete(id: Int)
  }
}
