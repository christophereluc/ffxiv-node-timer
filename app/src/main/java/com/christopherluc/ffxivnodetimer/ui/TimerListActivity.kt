package com.christopherluc.ffxivnodetimer.ui

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.loader.app.LoaderManager
import androidx.loader.content.CursorLoader
import androidx.loader.content.Loader
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.christopherluc.ffxivnodetimer.Constants
import com.christopherluc.ffxivnodetimer.R
import com.christopherluc.ffxivnodetimer.data.AsyncQueryHandlerWithCallback
import com.christopherluc.ffxivnodetimer.data.ProviderContracts
import com.christopherluc.ffxivnodetimer.databinding.ActivitySetTimersBinding
import com.christopherluc.ffxivnodetimer.databinding.CardTimerItemBinding
import com.christopherluc.ffxivnodetimer.model.NodeItem
import com.christopherluc.ffxivnodetimer.timer.NotificationService
import com.christopherluc.ffxivnodetimer.util.Util
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.Timer
import java.util.TimerTask

class TimerListActivity : AppCompatActivity(), LoaderManager.LoaderCallbacks<Cursor> {

  companion object {
    private const val COL_ID = 0
    private const val COL_TIME = 1
    private const val COL_NAME = 2
    private const val COL_ZONE = 3
    private const val COL_COORD = 4

    private val ITEM_COLUMNS =
      arrayOf(
        "${ProviderContracts.ItemEntry.TABLE_NAME}.${ProviderContracts.ItemEntry._ID}",
        ProviderContracts.ItemEntry.COLUMN_TIME,
        ProviderContracts.ItemEntry.COLUMN_NAME,
        ProviderContracts.ItemEntry.COLUMN_ZONE,
        ProviderContracts.ItemEntry.COLUMN_COORDINATES,
      )
  }

  private val handler = Handler(Looper.getMainLooper())
  private lateinit var adapter: TimerViewAdapter
  private lateinit var binding: ActivitySetTimersBinding
  private var timer: Timer? = null
  private lateinit var simpleDateFormat: SimpleDateFormat

  private val updateTextRunnable = Runnable {
    val text =
      "${getString(R.string.current_time)} ${simpleDateFormat.format(Util.getEorzeanTime())}"
    binding.timeText.text = text
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = DataBindingUtil.setContentView(this, R.layout.activity_set_timers)
    configureUi()
    setSupportActionBar(binding.toolbar)
    supportActionBar?.setDisplayHomeAsUpEnabled(true)
    LoaderManager.getInstance(this).initLoader(0, null, this)
  }

  override fun onOptionsItemSelected(item: MenuItem): Boolean {
    if (item.itemId == android.R.id.home) {
      onBackPressedDispatcher.onBackPressed()
      return true
    }
    return super.onOptionsItemSelected(item)
  }

  override fun onStart() {
    super.onStart()
    configureTimer()
  }

  override fun onStop() {
    super.onStop()
    timer?.cancel()
  }

  /** Exclude configure timer from this. We want that only running during onStart through onStop. */
  private fun configureUi() {
    configureAd()
    configureRecyclerView()
  }

  private fun configureRecyclerView() {
    adapter = TimerViewAdapter()
    val gridLayoutManager =
      GridLayoutManager(
        this,
        resources.getInteger(R.integer.grid_items),
        LinearLayoutManager.VERTICAL,
        false,
      )
    binding.recyclerview.layoutManager = gridLayoutManager
    binding.recyclerview.adapter = adapter
    binding.recyclerview.isNestedScrollingEnabled = false
  }

  private fun configureAd() {
    val adView: AdView? = findViewById(R.id.adView)
    if (adView != null) {
      MobileAds.initialize(applicationContext)
      val adRequest = AdRequest.Builder().build()
      adView.loadAd(adRequest)
    }
  }

  private fun configureTimer() {
    simpleDateFormat = SimpleDateFormat("hh:mm aa", Locale.US)
    simpleDateFormat.timeZone = TimeZone.getTimeZone("UTC")
    timer = Timer()
    timer?.schedule(
      object : TimerTask() {
        override fun run() {
          updateTime()
        }
      },
      0,
      1000,
    )
  }

  private fun updateTime() {
    handler.post(updateTextRunnable)
  }

  override fun onCreateLoader(id: Int, args: Bundle?): Loader<Cursor> =
    CursorLoader(
      this,
      ProviderContracts.ItemEntry.CONTENT_URI,
      ITEM_COLUMNS,
      "${ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED} = ?",
      arrayOf("1"),
      "${ProviderContracts.ItemEntry.COLUMN_TIME} ASC",
    )

  override fun onLoadFinished(loader: Loader<Cursor>, data: Cursor) {
    if (data.count > 0) {
      adapter.setData(data)
    } else {
      AlertDialog.Builder(this)
        .setMessage(getString(R.string.no_timers))
        .setPositiveButton(android.R.string.ok) { _, _ -> finish() }
        .setOnDismissListener { finish() }
        .show()
    }
  }

  override fun onLoaderReset(loader: Loader<Cursor>) {}

  private inner class TimerViewAdapter : RecyclerView.Adapter<TimerViewAdapter.ViewHolder>() {

    private var data: List<NodeItem> = emptyList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
      ViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.card_timer_item, parent, false),
      )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
      holder.cardItemBinding?.item = data[position]
    }

    override fun getItemCount(): Int = data.size

    fun setData(cursor: Cursor?) {
      val newData = mutableListOf<NodeItem>()
      if (cursor != null && cursor.moveToFirst()) {
        do {
          newData.add(getNodeFromCursor(cursor))
        } while (cursor.moveToNext())
      }
      val diffResult = Util.calculateNodeDiff(data, newData)
      data = newData
      diffResult.dispatchUpdatesTo(this)
    }

    private fun getNodeFromCursor(cursor: Cursor): NodeItem =
      NodeItem().apply {
        id = cursor.getInt(COL_ID)
        time = cursor.getString(COL_TIME)
        name = cursor.getString(COL_NAME)
        zone = cursor.getString(COL_ZONE)
        coord = cursor.getString(COL_COORD)
      }

    inner class ViewHolder(itemView: View) :
      RecyclerView.ViewHolder(itemView),
      View.OnClickListener,
      AsyncQueryHandlerWithCallback.QueryCallback {

      val cardItemBinding: CardTimerItemBinding? = DataBindingUtil.bind(itemView)

      init {
        itemView.setOnClickListener(this)
      }

      override fun onClick(view: View) {
        val position = bindingAdapterPosition
        if (position == RecyclerView.NO_POSITION) {
          return
        }
        val item = data[position]
        AlertDialog.Builder(this@TimerListActivity)
          .setTitle(getString(R.string.caution))
          .setMessage(getString(R.string.delete_item, item.name))
          .setPositiveButton(android.R.string.ok) { _, _ ->
            val uri = ProviderContracts.ItemEntry.CONTENT_URI
            val values =
              ContentValues().apply { put(ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED, 0) }
            AsyncQueryHandlerWithCallback(contentResolver, this)
              .startUpdate(
                0,
                null,
                uri,
                values,
                "${ProviderContracts.ItemEntry._ID} = ?",
                arrayOf(item.id.toString()),
              )
          }
          .setNegativeButton(android.R.string.cancel, null)
          .create()
          .show()
      }

      override fun onInsertComplete(successful: Boolean) {}

      override fun onDeleteComplete(successful: Boolean) {}

      override fun onQueryComplete(cursor: Cursor?) {}

      override fun onUpdateComplete(id: Int) {
        val alarmManager = getSystemService(ALARM_SERVICE) as? AlarmManager
        val newIntent =
          Intent(this@TimerListActivity, NotificationService::class.java).apply {
            putExtra(Constants.NODE_ID, id)
          }
        val pendingIntent =
          PendingIntent.getBroadcast(
            this@TimerListActivity,
            id,
            newIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        alarmManager?.cancel(pendingIntent)
      }
    }
  }
}
