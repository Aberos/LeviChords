package com.levichords.app.ui;

import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AbsListView;
import android.widget.AdapterView;

import com.levichords.app.R;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.Song;
import com.levichords.app.platform.Keyboard;

import java.util.List;

final class SongsScreen implements Navigation.Destination {
    private final SessionActivity activity;
    private final ListPanel panel;
    private final SongAdapter adapter;

    SongsScreen(final SessionActivity activity) {
        this.activity = activity;
        this.panel = new ListPanel(activity.findViewById(R.id.screen_songs));
        this.adapter = new SongAdapter(activity);
        panel.setTitle(R.string.nav_songs);
        panel.search().setVisibility(View.VISIBLE);
        panel.search().setSaveEnabled(false);
        panel.rows().setAdapter(adapter);
        panel.setAdd(R.string.new_song, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.startActivity(new Intent(activity, SongFormActivity.class));
            }
        });
        bindEvents();
    }

    void refresh() {
        String query = panel.search().getText().toString();
        List<Song> songs = activity.library().search(query);
        int count = songs.size();
        adapter.replace(songs);
        panel.setCount(activity.getResources().getQuantityString(R.plurals.song_count, count, count));
        int emptyMessage = query.trim().isEmpty() ? R.string.no_songs : R.string.no_songs_found;
        panel.showMessage(count == 0 ? activity.getString(emptyMessage) : "");
        panel.allowAdding(activity.can(Permission.ADD_SONG));
    }

    @Override
    public void onShown() {
        refresh();
    }

    @Override
    public void onHidden() {
        Keyboard.hide(panel.search());
    }

    private void bindEvents() {
        panel.rows().setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Keyboard.hide(panel.search());
                activity.startActivity(ReaderActivity.songIntent(activity, adapter.getItem(position).id()));
            }
        });
        panel.rows().setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
                if (scrollState == SCROLL_STATE_TOUCH_SCROLL) {
                    Keyboard.hide(panel.search());
                }
            }

            @Override
            public void onScroll(AbsListView view, int firstVisible, int visibleCount, int totalCount) {
            }
        });
        panel.search().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                refresh();
                panel.rows().setSelection(0);
            }
        });
    }
}
