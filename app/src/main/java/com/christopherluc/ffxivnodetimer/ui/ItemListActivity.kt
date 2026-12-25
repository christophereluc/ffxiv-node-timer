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
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.DialogFragment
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
import com.christopherluc.ffxivnodetimer.databinding.ActivityItemListBinding
import com.christopherluc.ffxivnodetimer.databinding.CardNodeItemBinding
import com.christopherluc.ffxivnodetimer.model.NodeItem
import com.christopherluc.ffxivnodetimer.timer.NotificationService
import com.christopherluc.ffxivnodetimer.util.Util
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.firebase.analytics.FirebaseAnalytics
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.Timer
import java.util.TimerTask

class ItemListActivity :
  AppCompatActivity(),
  AsyncQueryHandlerWithCallback.QueryCallback,
  AlarmDialogFragment.DialogListener,
  LoaderManager.LoaderCallbacks<Cursor> {

  companion object {
    private const val COL_ID = 0
    private const val COL_TIME = 1
    private const val COL_NAME = 2
    private const val COL_SLOT = 3
    private const val COL_ZONE = 4
    private const val COL_COORD = 5
    private const val COL_ENABLED = 6

    private val ITEM_COLUMNS =
      arrayOf(
        "${ProviderContracts.ItemEntry.TABLE_NAME}.${ProviderContracts.ItemEntry._ID}",
        ProviderContracts.ItemEntry.COLUMN_TIME,
        ProviderContracts.ItemEntry.COLUMN_NAME,
        ProviderContracts.ItemEntry.COLUMN_SLOT,
        ProviderContracts.ItemEntry.COLUMN_ZONE,
        ProviderContracts.ItemEntry.COLUMN_COORDINATES,
        ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED,
      )
  }

  private val handler = Handler(Looper.getMainLooper())
  private lateinit var timerListLauncher: ActivityResultLauncher<Intent>
  private lateinit var firebaseAnalytics: FirebaseAnalytics
  private lateinit var binding: ActivityItemListBinding
  private lateinit var adapter: RecyclerViewAdapter
  private var timer: Timer? = null
  private lateinit var simpleDateFormat: SimpleDateFormat

  private val updateTextRunnable = Runnable {
    val text =
      "${getString(R.string.current_time)} ${simpleDateFormat.format(Util.getEorzeanTime())}"
    binding.timeText.text = text
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    firebaseAnalytics = FirebaseAnalytics.getInstance(this)
    binding = DataBindingUtil.setContentView(this, R.layout.activity_item_list)
    configureUi()
    setSupportActionBar(binding.toolbar)

    timerListLauncher =
      registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Constants.RESULT_DELETED) {
          LoaderManager.getInstance(this).restartLoader(0, null, this)
        }
      }

    LoaderManager.getInstance(this).initLoader(0, null, this)
  }

  override fun onStart() {
    super.onStart()
    configureTimer()
  }

  override fun onStop() {
    super.onStop()
    timer?.cancel()
  }

  override fun onDestroy() {
    super.onDestroy()
    LoaderManager.getInstance(this).destroyLoader(0)
  }

  /** Exclude configure timer from this. We want that only running during onStart through onStop. */
  private fun configureUi() {
    configureAd()
    configureRecyclerView()
  }

  private fun configureAd() {
    val adView: AdView? = findViewById(R.id.adView)
    if (adView != null) {
      MobileAds.initialize(applicationContext)
      val adRequest = AdRequest.Builder().build()
      adView.loadAd(adRequest)
    }
  }

  private fun configureRecyclerView() {
    adapter = RecyclerViewAdapter()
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

  @Suppress("UNUSED_PARAMETER")
  fun onFabClicked(v: View) {
    timerListLauncher.launch(Intent(this, TimerListActivity::class.java))
  }

  override fun onInsertComplete(successful: Boolean) {}

  override fun onDeleteComplete(successful: Boolean) {}

  override fun onQueryComplete(cursor: Cursor?) {}

  override fun onUpdateComplete(id: Int) {}

  override fun onInsertClicked(id: Int) {
    val alarmManager = getSystemService(ALARM_SERVICE) as? AlarmManager
    val newIntent =
      Intent(this, NotificationService::class.java).apply {
        putExtra(Constants.NODE_ID, id)
      }
    val pendingIntent =
      PendingIntent.getService(
        this,
        id,
        newIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val item = adapter.getItemById(id) ?: return
    val alarm = Util.getNextRealTimeInMillis(item.time)
    Util.scheduleAlarm(alarmManager, alarm, pendingIntent)

    val uri = ProviderContracts.ItemEntry.CONTENT_URI
    val values = ContentValues().apply { put(ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED, 1) }
    AsyncQueryHandlerWithCallback(contentResolver, this)
      .startUpdate(
        id,
        null,
        uri,
        values,
        "${ProviderContracts.ItemEntry._ID} = ?",
        arrayOf(id.toString()),
      )
  }

  override fun onRemoveTimerClicked(id: Int) {
    val alarmManager = getSystemService(ALARM_SERVICE) as? AlarmManager
    val newIntent =
      Intent(this, NotificationService::class.java).apply {
        putExtra(Constants.NODE_ID, id)
      }
    val pendingIntent =
      PendingIntent.getService(
        this,
        id,
        newIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    alarmManager?.cancel(pendingIntent)

    val uri = ProviderContracts.ItemEntry.CONTENT_URI
    val values = ContentValues().apply { put(ProviderContracts.ItemEntry.COLUMN_TIMER_ENABLED, 0) }
    AsyncQueryHandlerWithCallback(contentResolver, this)
      .startUpdate(
        0,
        null,
        uri,
        values,
        "${ProviderContracts.ItemEntry._ID} = ?",
        arrayOf(id.toString()),
      )
  }

  override fun onCreateLoader(id: Int, args: Bundle?): Loader<Cursor> =
    CursorLoader(
      this,
      ProviderContracts.ItemEntry.CONTENT_URI,
      ITEM_COLUMNS,
      null,
      null,
      "${ProviderContracts.ItemEntry.COLUMN_TIME} ASC",
    )

  override fun onLoadFinished(loader: Loader<Cursor>, data: Cursor) {
    adapter.setData(data)
  }

  override fun onLoaderReset(loader: Loader<Cursor>) {
    adapter.setData(null)
  }

  private inner class RecyclerViewAdapter : RecyclerView.Adapter<RecyclerViewAdapter.ViewHolder>() {

    private var data: List<NodeItem> = emptyList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
      ViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.card_node_item, parent, false),
      )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
      holder.cardItemBinding?.item = data[position]
    }

    fun getItemById(id: Int): NodeItem? = data.firstOrNull { it.id == id }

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
      NodeItem(
        cursor.getInt(COL_ID),
        cursor.getString(COL_TIME),
        cursor.getString(COL_NAME),
        cursor.getInt(COL_SLOT),
        cursor.getString(COL_ZONE),
        cursor.getString(COL_COORD),
        cursor.getInt(COL_ENABLED) == 1,
      )

    inner class ViewHolder(itemView: View) :
      RecyclerView.ViewHolder(itemView), View.OnClickListener {

      val cardItemBinding: CardNodeItemBinding? = DataBindingUtil.bind(itemView)

      init {
        itemView.setOnClickListener(this)
      }

      override fun onClick(view: View) {
        val position = bindingAdapterPosition
        if (position == RecyclerView.NO_POSITION) {
          return
        }
        val newFragment: DialogFragment = AlarmDialogFragment()
        val currentNode = data[position]
        val bundle = Bundle().apply { putParcelable(Constants.NODE, currentNode) }
        newFragment.arguments = bundle
        newFragment.show(supportFragmentManager, "alarm")

        val params =
          Bundle().apply {
            putString(FirebaseAnalytics.Param.ITEM_ID, currentNode.name)
          }
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT, params)
        firebaseAnalytics.logEvent("test_event", params)
      }
    }
  }
}
