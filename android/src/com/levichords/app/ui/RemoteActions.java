package com.levichords.app.ui;

import android.app.Activity;

import com.levichords.app.data.ApiException;
import com.levichords.app.data.SessionRepository;
import com.levichords.app.platform.BackgroundRunner;
import com.levichords.app.state.LibraryStore;

final class RemoteActions {
    private final Activity activity;
    private final BackgroundRunner runner;
    private final SessionRepository session;
    private final LibraryStore store;

    RemoteActions(Activity activity, BackgroundRunner runner, SessionRepository session, LibraryStore store) {
        this.activity = activity;
        this.runner = runner;
        this.session = session;
        this.store = store;
    }

    <T> void read(BackgroundRunner.Task<T> task, final BackgroundRunner.Callback<T> callback) {
        final String token = session.token();
        runner.run(task, new BackgroundRunner.Callback<T>() {
            @Override
            public void onSuccess(T result) {
                if (!activity.isDestroyed()) {
                    callback.onSuccess(result);
                }
            }

            @Override
            public void onFailure(Exception error) {
                if (!activity.isDestroyed()) {
                    callback.onFailure(error);
                }
                store.signOutWhenRefused(error, token);
            }
        });
    }

    <T> void write(final BackgroundRunner.Task<T> task, final BackgroundRunner.Callback<T> callback) {
        read(new BackgroundRunner.Task<T>() {
            @Override
            public T run() throws Exception {
                T result = task.run();
                refreshLibrary();
                return result;
            }
        }, new BackgroundRunner.Callback<T>() {
            @Override
            public void onSuccess(T result) {
                store.notifyChanged();
                callback.onSuccess(result);
            }

            @Override
            public void onFailure(Exception error) {
                callback.onFailure(error);
            }
        });
    }

    private boolean refreshLibrary() {
        try {
            store.synchronizeNow();
            return true;
        } catch (ApiException exception) {
            return false;
        }
    }
}
