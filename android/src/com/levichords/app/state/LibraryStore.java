package com.levichords.app.state;

import android.os.Handler;
import android.os.Looper;

import com.levichords.app.data.ApiException;
import com.levichords.app.data.LeviChordsApi;
import com.levichords.app.data.LibraryDatabase;
import com.levichords.app.data.LoginResult;
import com.levichords.app.data.SessionRepository;
import com.levichords.app.domain.Library;
import com.levichords.app.platform.BackgroundRunner;

import java.util.ArrayList;
import java.util.List;

public final class LibraryStore {
    public interface Listener {
        void onLibraryChanged();

        void onSignedOut();
    }

    private static final long SYNC_INTERVAL_MILLISECONDS = 3 * 60 * 1000;

    private final Handler mainThread = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new ArrayList<Listener>();
    private final BackgroundRunner runner;
    private final LeviChordsApi api;
    private final LibraryDatabase database;
    private final SessionRepository session;
    private final Synchronizer synchronizer;
    private final Runnable periodicSync = new Runnable() {
        @Override
        public void run() {
            sync();
        }
    };

    private volatile Library library;
    private boolean syncing;
    private Exception lastError;

    public LibraryStore(BackgroundRunner runner, LeviChordsApi api, LibraryDatabase database,
                        SessionRepository session) {
        this.runner = runner;
        this.api = api;
        this.database = database;
        this.session = session;
        this.synchronizer = new Synchronizer(api, database, session);
        this.library = session.isLoggedIn() ? database.load() : Library.empty();
    }

    public Library library() {
        return library;
    }

    public boolean isSyncing() {
        return syncing;
    }

    public Exception lastError() {
        return lastError;
    }

    public long syncedAt() {
        return session.syncedAt();
    }

    public void subscribe(Listener listener) {
        listeners.add(listener);
        if (listeners.size() == 1) {
            sync();
        }
    }

    public boolean unsubscribe(Listener listener) {
        boolean wasSubscribed = listeners.remove(listener);
        if (listeners.isEmpty()) {
            mainThread.removeCallbacks(periodicSync);
        }
        return wasSubscribed;
    }

    public void sync() {
        mainThread.removeCallbacks(periodicSync);
        if (syncing || !session.isLoggedIn()) {
            return;
        }
        syncing = true;
        notifyChanged();
        final String token = session.token();
        runner.run(new BackgroundRunner.Task<Void>() {
            @Override
            public Void run() throws Exception {
                synchronizeNow();
                return null;
            }
        }, new BackgroundRunner.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                finishSync(null);
            }

            @Override
            public void onFailure(Exception error) {
                finishSync(error);
                boolean forbidden = error instanceof ApiException && ((ApiException) error).isForbidden();
                if (forbidden && token.equals(session.token())) {
                    signOut();
                }
                signOutWhenRefused(error, token);
            }
        });
    }

    public void synchronizeNow() throws ApiException {
        library = synchronizer.synchronize(library);
    }

    public void notifyChanged() {
        for (Listener listener : new ArrayList<Listener>(listeners)) {
            listener.onLibraryChanged();
        }
    }

    public void signIn(LoginResult login) {
        session.open(login);
        lastError = null;
        sync();
    }

    public void signOut() {
        final String token = session.token();
        session.close();
        runner.run(new BackgroundRunner.Task<Void>() {
            @Override
            public Void run() throws Exception {
                database.clear();
                library = Library.empty();
                if (token != null) {
                    api.logout(token);
                }
                return null;
            }
        }, new BackgroundRunner.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
            }

            @Override
            public void onFailure(Exception error) {
            }
        });
        for (Listener listener : new ArrayList<Listener>(listeners)) {
            listener.onSignedOut();
        }
    }

    public void signOutWhenRefused(Exception error, String usedToken) {
        boolean refused = error instanceof ApiException && ((ApiException) error).isUnauthorized();
        if (refused && usedToken != null && usedToken.equals(session.token())) {
            signOut();
        }
    }

    private void finishSync(Exception error) {
        syncing = false;
        lastError = error;
        if (!listeners.isEmpty()) {
            mainThread.postDelayed(periodicSync, SYNC_INTERVAL_MILLISECONDS);
        }
        notifyChanged();
    }
}
