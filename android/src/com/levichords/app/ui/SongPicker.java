package com.levichords.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;

import com.levichords.app.R;
import com.levichords.app.domain.Library;
import com.levichords.app.domain.Song;
import com.levichords.app.platform.Keyboard;

final class SongPicker {
    interface Listener {
        void onPicked(Song song);
    }

    private SongPicker() {
    }

    static void show(Activity activity, final Library library, final Listener listener) {
        View content = activity.getLayoutInflater().inflate(R.layout.dialog_song_picker, null);
        final SongAdapter adapter = new SongAdapter(activity);
        final EditText search = (EditText) content.findViewById(R.id.picker_search);
        ListView songs = (ListView) content.findViewById(R.id.picker_songs);
        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.choose_song)
                .setView(content)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        adapter.replace(library.songs());
        songs.setAdapter(adapter);
        songs.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Keyboard.hide(search);
                dialog.dismiss();
                listener.onPicked(adapter.getItem(position));
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                adapter.replace(library.search(text.toString()));
            }
        });
        dialog.show();
    }
}
