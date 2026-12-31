package com.levichords.app.ui;

import android.content.Context;

import com.levichords.app.domain.Song;

final class SongAdapter extends RowAdapter<Song> {
    SongAdapter(Context context) {
        super(context);
    }

    @Override
    void bind(RowViews row, Song song, int position) {
        row.hideTile();
        row.show(song.title(), song.artist(), song.key());
    }
}
