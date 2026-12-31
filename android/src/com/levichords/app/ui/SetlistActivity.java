package com.levichords.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;

import com.levichords.app.R;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.Setlist;
import com.levichords.app.domain.SetlistItem;
import com.levichords.app.domain.Song;
import com.levichords.app.platform.BackgroundRunner;

public final class SetlistActivity extends SessionActivity {
    private static final String EXTRA_SETLIST = "setlist";

    private long setlistId;
    private TitleBar titleBar;
    private RowAdapter<SetlistItem> adapter;

    static Intent intent(Context context, long setlistId) {
        return new Intent(context, SetlistActivity.class).putExtra(EXTRA_SETLIST, setlistId);
    }

    @Override
    void onReady(Bundle savedInstanceState) {
        setContentView(R.layout.activity_setlist);
        setlistId = getIntent().getLongExtra(EXTRA_SETLIST, 0);
        titleBar = new TitleBar(this);
        adapter = new RowAdapter<SetlistItem>(this) {
            @Override
            void bind(RowViews row, SetlistItem item, int position) {
                Song song = library().song(item.songId());
                row.showTile(String.valueOf(position + 1), "");
                if (song == null) {
                    row.show(getString(R.string.song_missing), "", "");
                } else {
                    row.show(song.title(), song.artist(), song.keyAt(item.semitones()));
                }
            }
        };
        ListView songs = (ListView) findViewById(R.id.setlist_songs);
        songs.setAdapter(adapter);
        songs.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                startActivity(ReaderActivity.setlistIntent(SetlistActivity.this, setlistId, position + 1));
            }
        });
        bindActions();
    }

    @Override
    public void onLibraryChanged() {
        Setlist setlist = library().setlist(setlistId);
        if (setlist == null) {
            if (!isFinishing()) {
                toast(R.string.setlist_missing);
                finish();
            }
            return;
        }
        titleBar.setTitle(getString(R.string.setlist_title, setlist.date().weekday(), setlist.date().numeric()),
                setlist.description());
        adapter.replace(setlist.items());
        findViewById(R.id.setlist_message).setVisibility(setlist.items().isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void bindActions() {
        if (can(Permission.CHANGE_SETLIST)) {
            titleBar.setEdit(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    startActivity(SetlistFormActivity.intent(SetlistActivity.this, setlistId));
                }
            });
        }
        if (can(Permission.DELETE_SETLIST)) {
            titleBar.setDelete(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmDelete();
                }
            });
        }
    }

    private void confirmDelete() {
        Confirmation.ask(this, getString(R.string.setlist_delete_question), R.string.action_delete, new Runnable() {
            @Override
            public void run() {
                delete();
            }
        });
    }

    private void delete() {
        remote().read(new BackgroundRunner.Task<Void>() {
            @Override
            public Void run() throws Exception {
                app().api().deleteSetlist(setlistId);
                return null;
            }
        }, new BackgroundRunner.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                toast(R.string.setlist_deleted);
                finish();
                app().store().sync();
            }

            @Override
            public void onFailure(Exception error) {
                toast(ErrorMessages.describe(SetlistActivity.this, error));
            }
        });
    }
}
