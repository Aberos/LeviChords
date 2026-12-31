package com.levichords.app.ui;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.state.LibraryStore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class SyncStatus {
    private static final String DAY_FORMAT = "dd/MM";
    private static final String TIME_FORMAT = "HH:mm";
    private static final String DAY_AND_TIME_FORMAT = "dd/MM HH:mm";

    private final Context context;
    private final LibraryStore store;
    private final TextView status;

    SyncStatus(Context context, final LibraryStore store, TextView status, View button) {
        this.context = context;
        this.store = store;
        this.status = status;
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                store.sync();
            }
        });
    }

    void refresh() {
        status.setText(describe());
        boolean failed = store.lastError() != null && !store.isSyncing();
        status.setTextColor(context.getResources().getColor(failed ? R.color.danger : R.color.muted));
    }

    private String describe() {
        if (store.isSyncing()) {
            return context.getString(R.string.sync_running);
        }
        boolean neverSynced = store.syncedAt() == 0;
        if (store.lastError() != null) {
            String reason = ErrorMessages.describe(context, store.lastError());
            return neverSynced ? reason
                    : context.getString(R.string.sync_failed, reason, format(DAY_AND_TIME_FORMAT, store.syncedAt()));
        }
        return neverSynced ? context.getString(R.string.sync_never)
                : context.getString(R.string.sync_done, when(store.syncedAt()));
    }

    private String when(long time) {
        boolean today = format(DAY_FORMAT, time).equals(format(DAY_FORMAT, System.currentTimeMillis()));
        return today ? context.getString(R.string.time_today, format(TIME_FORMAT, time))
                : context.getString(R.string.time_other_day, format(DAY_AND_TIME_FORMAT, time));
    }

    private static String format(String pattern, long time) {
        return new SimpleDateFormat(pattern, Locale.US).format(new Date(time));
    }
}
