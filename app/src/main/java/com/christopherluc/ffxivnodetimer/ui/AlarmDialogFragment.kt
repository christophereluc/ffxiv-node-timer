package com.christopherluc.ffxivnodetimer.ui

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.os.BundleCompat
import androidx.fragment.app.DialogFragment
import com.christopherluc.ffxivnodetimer.Constants
import com.christopherluc.ffxivnodetimer.R
import com.christopherluc.ffxivnodetimer.model.NodeItem

class AlarmDialogFragment : DialogFragment() {

  private var listener: DialogListener? = null

  override fun onAttach(context: Context) {
    super.onAttach(context)
    listener = context as? DialogListener
  }

  override fun onDetach() {
    super.onDetach()
    listener = null
  }

  override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
    val builder = AlertDialog.Builder(requireActivity())
    val node = arguments?.let {
      BundleCompat.getParcelable(it, Constants.NODE, NodeItem::class.java)
    }

    node?.let {
      if (it.timerEnabled.get()) {
        builder
          .setMessage(getString(R.string.delete_item, it.name))
          .setPositiveButton(R.string.delete) { _, _ -> listener?.onRemoveTimerClicked(it.id) }
          .setNegativeButton(R.string.cancel) { dialog, _ -> dialog.cancel() }
      } else {
        builder
          .setMessage(getString(R.string.alarm_message, it.name))
          .setPositiveButton(R.string.set_alarm) { _, _ ->
            listener?.onInsertClicked(it.id)
            dismiss()
          }
          .setNegativeButton(R.string.cancel) { dialog, _ -> dialog.cancel() }
      }
    }

    return builder.create()
  }

  interface DialogListener {
    fun onInsertClicked(id: Int)

    fun onRemoveTimerClicked(id: Int)
  }
}
