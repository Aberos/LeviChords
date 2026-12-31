package com.levichords.app.ui;

import android.content.Intent;
import android.os.Bundle;

import com.levichords.app.R;
import com.levichords.app.domain.Library;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.Profile;
import com.levichords.app.platform.ConnectivityWatcher;
import com.levichords.app.state.LibraryStore;

abstract class SessionActivity extends BaseActivity implements LibraryStore.Listener {
    private final ConnectivityWatcher connectivity = new ConnectivityWatcher(new Runnable() {
        @Override
        public void run() {
            app().store().sync();
        }
    });
    private RemoteActions remote;

    @Override
    protected final void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!app().session().isLoggedIn()) {
            openLogin();
            return;
        }
        remote = new RemoteActions(this, app().runner(), app().session(), app().store());
        onReady(savedInstanceState);
    }

    abstract void onReady(Bundle savedInstanceState);

    @Override
    protected void onStart() {
        super.onStart();
        if (isFinishing()) {
            return;
        }
        if (!app().session().isLoggedIn()) {
            openLogin();
            return;
        }
        connectivity.start(this);
        app().store().subscribe(this);
        onLibraryChanged();
    }

    @Override
    protected void onStop() {
        if (app().store().unsubscribe(this)) {
            connectivity.stop(this);
        }
        super.onStop();
    }

    @Override
    public void onSignedOut() {
        toast(R.string.signed_out);
        openLogin();
    }

    Library library() {
        return app().store().library();
    }

    final RemoteActions remote() {
        return remote;
    }

    final boolean can(Permission permission) {
        Profile profile = app().session().profile();
        return profile != null && profile.can(permission);
    }

    private void openLogin() {
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
