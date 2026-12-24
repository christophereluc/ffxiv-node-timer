package com.christopherluc.ffxivnodetimer.activity;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.os.BundleCompat;
import androidx.fragment.app.DialogFragment;

import com.christopherluc.ffxivnodetimer.Constants;
import com.christopherluc.ffxivnodetimer.R;
import com.christopherluc.ffxivnodetimer.model.NodeItem;

public class AlarmDialogFragment extends DialogFragment {

    private DialogListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            mListener = (DialogListener) context;
        } catch (ClassCastException e) {
            //Listener not implemented
        }

    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        // Use the Builder class for convenient dialog construction
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());

        //Get arguments if there are any
        Bundle bundle = getArguments();
        final NodeItem node = bundle != null
                ? BundleCompat.getParcelable(bundle, Constants.NODE, NodeItem.class)
                : null;

        if (node != null) {
            if (node.timerEnabled.get()) {
                builder.setMessage(getString(R.string.delete_item, node.name))
                        .setPositiveButton(R.string.delete, (dialogInterface, i) -> {
                            if (mListener != null) {
                                mListener.onRemoveTimerClicked(node.id);
                            }
                        })
                        .setNegativeButton(R.string.cancel, (dialog, id) -> dialog.cancel());
            } else {
                builder.setMessage(getString(R.string.alarm_message, node.name))
                        .setPositiveButton(R.string.set_alarm, (dialogInterface, i) -> {
                            if (mListener != null) {
                                mListener.onInsertClicked(node.id);
                            }
                            dismiss();
                        })
                        .setNegativeButton(R.string.cancel, (dialog, id) -> dialog.cancel());
            }

        }
        // Create the AlertDialog object and return it
        return builder.create();
    }

    public interface DialogListener {
        void onInsertClicked(int id);

        void onRemoveTimerClicked(int id);
    }


}

