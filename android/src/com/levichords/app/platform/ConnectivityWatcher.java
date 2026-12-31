package com.levichords.app.platform;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

public final class ConnectivityWatcher extends BroadcastReceiver {
    private final Runnable onConnected;
    private boolean connected = true;

    public ConnectivityWatcher(Runnable onConnected) {
        this.onConnected = onConnected;
    }

    public void start(Context context) {
        context.registerReceiver(this, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
    }

    public void stop(Context context) {
        context.unregisterReceiver(this);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo network = manager.getActiveNetworkInfo();
        boolean nowConnected = network != null && network.isConnected();
        if (nowConnected && !connected) {
            onConnected.run();
        }
        connected = nowConnected;
    }
}
