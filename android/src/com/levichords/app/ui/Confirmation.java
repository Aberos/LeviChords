package com.levichords.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;

import com.levichords.app.R;

final class Confirmation {
    private Confirmation() {
    }

    static void ask(Activity activity, String question, int confirmTextId, final Runnable onConfirmed) {
        new AlertDialog.Builder(activity)
                .setMessage(question)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(confirmTextId, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int button) {
                        onConfirmed.run();
                    }
                })
                .show();
    }
}
