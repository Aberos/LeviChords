package com.levichords.app;

import android.app.Application;
import android.content.Context;

import com.levichords.app.data.LeviChordsApi;
import com.levichords.app.data.LibraryDatabase;
import com.levichords.app.data.ReadingPreferencesRepository;
import com.levichords.app.data.SecureConnections;
import com.levichords.app.data.SessionRepository;
import com.levichords.app.platform.BackgroundRunner;
import com.levichords.app.state.LibraryStore;

public final class LeviChordsApplication extends Application {
    private final BackgroundRunner runner = new BackgroundRunner();
    private SessionRepository session;
    private ReadingPreferencesRepository readingPreferences;
    private LeviChordsApi api;
    private LibraryStore store;

    public static LeviChordsApplication from(Context context) {
        return (LeviChordsApplication) context.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        session = new SessionRepository(this);
        readingPreferences = new ReadingPreferencesRepository(this);
        api = new LeviChordsApi(session, SecureConnections.create(this));
        store = new LibraryStore(runner, api, new LibraryDatabase(this), session);
    }

    public BackgroundRunner runner() {
        return runner;
    }

    public SessionRepository session() {
        return session;
    }

    public ReadingPreferencesRepository readingPreferences() {
        return readingPreferences;
    }

    public LeviChordsApi api() {
        return api;
    }

    public LibraryStore store() {
        return store;
    }
}
