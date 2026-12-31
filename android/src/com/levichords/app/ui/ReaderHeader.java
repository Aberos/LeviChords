package com.levichords.app.ui;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.domain.Song;
import com.levichords.app.domain.SongReading;

final class ReaderHeader {
    interface Listener {
        void onOpenNumber(int number);

        void onRestoreKey();

        void onEndOfSetlist();
    }

    private final Activity activity;
    private final Listener listener;
    private final TitleBar titleBar;
    private final TextView key;
    private final TextView restore;
    private final TextView continueButton;

    ReaderHeader(Activity activity, final Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.titleBar = new TitleBar(activity);
        key = (TextView) activity.findViewById(R.id.reader_key);
        restore = (TextView) activity.findViewById(R.id.reader_restore);
        continueButton = (TextView) activity.findViewById(R.id.reader_continue);
        restore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                listener.onRestoreKey();
            }
        });
    }

    TitleBar titleBar() {
        return titleBar;
    }

    void show(SongReading reading, int semitones) {
        Song song = reading.song();
        titleBar.setTitle(song.title(), song.artist());
        String shownKey = song.keyAt(semitones);
        key.setText(shownKey);
        key.setVisibility(shownKey.isEmpty() ? View.GONE : View.VISIBLE);
        restore.setText(restoreText(reading));
        restore.setVisibility(semitones == reading.plannedSemitones() ? View.GONE : View.VISIBLE);
        showPager(reading);
    }

    void showContinueButton(SongReading reading, boolean allowed) {
        continueButton.setVisibility(allowed && reading.isInSetlist() ? View.VISIBLE : View.GONE);
    }

    private String restoreText(SongReading reading) {
        String plannedKey = reading.song().keyAt(reading.plannedSemitones());
        if (plannedKey.isEmpty()) {
            return activity.getString(R.string.key_restore);
        }
        return activity.getString(reading.isInSetlist() ? R.string.key_restore_planned
                : R.string.key_restore_original, plannedKey);
    }

    private void showPager(SongReading reading) {
        activity.findViewById(R.id.reader_pager).setVisibility(reading.isInSetlist() ? View.VISIBLE : View.GONE);
        if (!reading.isInSetlist()) {
            return;
        }
        ((TextView) activity.findViewById(R.id.reader_counter)).setText(
                activity.getString(R.string.setlist_counter, reading.number(), reading.total()));
        showStep(R.id.reader_previous, Icon.PREVIOUS, reading.hasPrevious(), reading.number() - 1);
        showStep(R.id.reader_next, Icon.NEXT, reading.hasNext(), reading.number() + 1);
        continueButton.setText(continueText(reading));
        final boolean hasNext = reading.hasNext();
        final int nextNumber = reading.number() + 1;
        continueButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (hasNext) {
                    listener.onOpenNumber(nextNumber);
                } else {
                    listener.onEndOfSetlist();
                }
            }
        });
    }

    private String continueText(SongReading reading) {
        if (!reading.hasNext()) {
            return activity.getString(R.string.end_of_setlist);
        }
        if (reading.nextSong() == null) {
            return activity.getString(R.string.action_next);
        }
        String title = reading.nextSong().title();
        return reading.nextKey().isEmpty() ? activity.getString(R.string.next_song, title)
                : activity.getString(R.string.next_song_with_key, title, reading.nextKey());
    }

    private void showStep(int viewId, Icon icon, boolean enabled, final int number) {
        IconView button = (IconView) activity.findViewById(viewId);
        button.show(icon, enabled ? R.color.text : R.color.disabled);
        button.setEnabled(enabled);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                listener.onOpenNumber(number);
            }
        });
    }
}
