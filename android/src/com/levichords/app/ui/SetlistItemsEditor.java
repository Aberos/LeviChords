package com.levichords.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.domain.Library;
import com.levichords.app.domain.SetlistItem;
import com.levichords.app.domain.Song;
import com.levichords.app.domain.Transposition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class SetlistItemsEditor {
    interface LibrarySource {
        Library library();
    }

    private final Activity activity;
    private final LibrarySource source;
    private final ViewGroup container;
    private final List<SetlistItem> items = new ArrayList<SetlistItem>();

    SetlistItemsEditor(Activity activity, LibrarySource source, ViewGroup container) {
        this.activity = activity;
        this.source = source;
        this.container = container;
    }

    List<SetlistItem> items() {
        return new ArrayList<SetlistItem>(items);
    }

    void replace(List<SetlistItem> newItems) {
        items.clear();
        items.addAll(newItems);
        render();
    }

    void add() {
        SongPicker.show(activity, source.library(), new SongPicker.Listener() {
            @Override
            public void onPicked(Song song) {
                items.add(new SetlistItem(song.id(), 0));
                render();
            }
        });
    }

    void render() {
        container.removeAllViews();
        for (int position = 0; position < items.size(); position++) {
            container.addView(createRow(position));
        }
    }

    private View createRow(final int position) {
        View row = activity.getLayoutInflater().inflate(R.layout.row_setlist_form, container, false);
        SetlistItem item = items.get(position);
        Song song = source.library().song(item.songId());
        ((TextView) row.findViewById(R.id.item_number)).setText(String.valueOf(position + 1));
        TextView songButton = (TextView) row.findViewById(R.id.item_song);
        songButton.setText(song == null ? activity.getString(R.string.song_missing) : song.fullTitle());
        songButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                changeSong(position);
            }
        });
        TextView semitonesButton = (TextView) row.findViewById(R.id.item_semitones);
        semitonesButton.setText(describe(song, item.semitones()));
        semitonesButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseSemitones(position);
            }
        });
        bindMove(row, R.id.item_up, Icon.UP, position, position - 1);
        bindMove(row, R.id.item_down, Icon.DOWN, position, position + 1);
        bindRemove(row, position);
        return row;
    }

    private void bindMove(View row, int viewId, Icon icon, final int from, final int to) {
        boolean possible = to >= 0 && to < items.size();
        IconView button = (IconView) row.findViewById(viewId);
        button.show(icon, possible ? R.color.text : R.color.disabled);
        button.setEnabled(possible);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Collections.swap(items, from, to);
                render();
            }
        });
    }

    private void bindRemove(View row, final int position) {
        IconView button = (IconView) row.findViewById(R.id.item_remove);
        button.show(Icon.CLOSE, R.color.danger);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                items.remove(position);
                render();
            }
        });
    }

    private void changeSong(final int position) {
        SongPicker.show(activity, source.library(), new SongPicker.Listener() {
            @Override
            public void onPicked(Song song) {
                items.set(position, new SetlistItem(song.id(), items.get(position).semitones()));
                render();
            }
        });
    }

    private void chooseSemitones(final int position) {
        final SetlistItem item = items.get(position);
        Song song = source.library().song(item.songId());
        String[] options = new String[Transposition.MAX - Transposition.MIN + 1];
        for (int index = 0; index < options.length; index++) {
            options[index] = describe(song, index + Transposition.MIN);
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.choose_semitones)
                .setSingleChoiceItems(options, item.semitones() - Transposition.MIN,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int index) {
                                items.set(position, new SetlistItem(item.songId(), index + Transposition.MIN));
                                dialog.dismiss();
                                render();
                            }
                        })
                .show();
    }

    private String describe(Song song, int semitones) {
        String shift = semitones > 0 ? "+" + semitones : String.valueOf(semitones);
        String text = semitones == 0 ? activity.getString(R.string.semitones_original) : shift;
        String key = song == null ? "" : song.keyAt(semitones);
        return key.isEmpty() ? text : activity.getString(R.string.semitones_with_key, text, key);
    }
}
