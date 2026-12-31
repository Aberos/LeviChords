package com.levichords.app.platform;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class BackgroundRunner {
    public interface Task<T> {
        T run() throws Exception;
    }

    public interface Callback<T> {
        void onSuccess(T result);

        void onFailure(Exception error);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainThread = new Handler(Looper.getMainLooper());

    public <T> void run(final Task<T> task, final Callback<T> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    deliverSuccess(task.run(), callback);
                } catch (Exception error) {
                    deliverFailure(error, callback);
                }
            }
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private <T> void deliverSuccess(final T result, final Callback<T> callback) {
        mainThread.post(new Runnable() {
            @Override
            public void run() {
                callback.onSuccess(result);
            }
        });
    }

    private <T> void deliverFailure(final Exception error, final Callback<T> callback) {
        mainThread.post(new Runnable() {
            @Override
            public void run() {
                callback.onFailure(error);
            }
        });
    }
}
