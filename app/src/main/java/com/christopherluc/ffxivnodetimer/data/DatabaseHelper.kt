package com.christopherluc.ffxivnodetimer.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction

class DatabaseHelper(context: Context?) :
  SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

  companion object {
    internal const val DATABASE_NAME = "node.db"
    // If you change the database schema, you must increment the database version.
    private const val DATABASE_VERSION = 1
  }

  override fun onCreate(sqLiteDatabase: SQLiteDatabase) {
    val sqlCreateItemTable =
      "CREATE TABLE ${ProviderContracts.ItemEntry.TABLE_NAME} (" +
        "${ProviderContracts.ItemEntry._ID} INTEGER PRIMARY KEY," +
        "${ProviderContracts.ItemEntry.COLUMN_TIME} TEXT NOT NULL, " +
        "${ProviderContracts.ItemEntry.COLUMN_NAME} TEXT NOT NULL, " +
        "${ProviderContracts.ItemEntry.COLUMN_SLOT} INTEGER NOT NULL, " +
        "${ProviderContracts.ItemEntry.COLUMN_ZONE} TEXT NOT NULL, " +
        "${ProviderContracts.ItemEntry.COLUMN_COORDINATES} TEXT NOT NULL, " +
        "${ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED} INTEGER DEFAULT 0" +
        " );"

    sqLiteDatabase.execSQL(sqlCreateItemTable)
    insertRows(sqLiteDatabase)
  }

  private fun insertRows(database: SQLiteDatabase?) {
    val db = database ?: writableDatabase

    db.transaction {
      for (miner in DefaultQueries.MINER_ITEMS) {
        val value = ContentValues()
        value.put(ProviderContracts.ItemEntry._ID, miner.id)
        value.put(ProviderContracts.ItemEntry.COLUMN_NAME, miner.name)
        value.put(ProviderContracts.ItemEntry.COLUMN_ZONE, miner.zone)
        value.put(ProviderContracts.ItemEntry.COLUMN_TIME, miner.time)
        value.put(ProviderContracts.ItemEntry.COLUMN_SLOT, miner.slot)
        value.put(ProviderContracts.ItemEntry.COLUMN_COORDINATES, miner.coord)
        insert(ProviderContracts.ItemEntry.TABLE_NAME, null, value)
      }
    }
  }

  override fun onUpgrade(sqLiteDatabase: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    sqLiteDatabase.execSQL("DROP TABLE IF EXISTS ${ProviderContracts.ItemEntry.TABLE_NAME}")
    onCreate(sqLiteDatabase)
  }
}
