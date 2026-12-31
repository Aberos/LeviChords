package com.levichords.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.ServiceDate;
import com.levichords.app.domain.Setlist;

public final class MainActivity extends SessionActivity {
    private static final String STATE_SCREEN = "screen";

    private SetlistsScreen setlists;
    private SongsScreen songs;
    private UsersScreen users;
    private Navigation navigation;
    private SyncStatus syncStatus;

    @Override
    void onReady(Bundle savedInstanceState) {
        setContentView(R.layout.activity_main);
        setlists = new SetlistsScreen(this);
        songs = new SongsScreen(this);
        users = new UsersScreen(this);
        syncStatus = new SyncStatus(this, app().store(), (TextView) findViewById(R.id.sync_status),
                findViewById(R.id.sync_button));

        navigation = new Navigation(this);
        navigation.addScreen(R.id.nav_setlists, R.id.screen_setlists, Icon.SETLIST, setlists);
        navigation.addScreen(R.id.nav_songs, R.id.screen_songs, Icon.SONG, songs);
        navigation.addScreen(R.id.nav_users, R.id.screen_users, Icon.USERS, users);
        navigation.addScreen(R.id.nav_account, R.id.screen_account, Icon.PERSON, new AccountScreen(this));
        navigation.selectAt(savedInstanceState == null ? 0 : savedInstanceState.getInt(STATE_SCREEN));
        if (savedInstanceState == null) {
            openNextSetlist();
        }
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (findViewById(R.id.screen_users).getVisibility() == View.VISIBLE) {
            users.load();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (navigation != null) {
            state.putInt(STATE_SCREEN, navigation.position());
        }
    }

    @Override
    public void onLibraryChanged() {
        setlists.refresh();
        songs.refresh();
        syncStatus.refresh();
        findViewById(R.id.nav_users).setVisibility(can(Permission.VIEW_USERS) ? View.VISIBLE : View.GONE);
    }

    private void openNextSetlist() {
        Setlist next = library().nextSetlist(ServiceDate.today());
        if (next != null) {
            startActivity(SetlistActivity.intent(this, next.id()));
        }
    }
}
