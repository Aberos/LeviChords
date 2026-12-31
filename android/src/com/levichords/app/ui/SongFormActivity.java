package com.levichords.app.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.data.ApiException;
import com.levichords.app.domain.ReadingPreferences;
import com.levichords.app.domain.SheetParser;
import com.levichords.app.domain.Song;
import com.levichords.app.platform.BackgroundRunner;
import com.levichords.app.platform.Keyboard;

public final class SongFormActivity extends SessionActivity {
    private static final String EXTRA_SONG = "song";
    private static final String CONTENT_FIELD = "content";
    private static final int PREVIEW_FONT_SIZE = 16;

    private long songId;
    private TitleBar titleBar;
    private FormField title;
    private FormField artist;
    private FormField key;
    private EditText content;
    private TextView contentError;
    private View editor;
    private View preview;
    private FormErrors errors;

    static Intent intent(Context context, long songId) {
        return new Intent(context, SongFormActivity.class).putExtra(EXTRA_SONG, songId);
    }

    @Override
    void onReady(Bundle savedInstanceState) {
        setContentView(R.layout.activity_song_form);
        songId = getIntent().getLongExtra(EXTRA_SONG, 0);
        title = (FormField) findViewById(R.id.song_title);
        artist = (FormField) findViewById(R.id.song_artist);
        key = (FormField) findViewById(R.id.song_key);
        content = (EditText) findViewById(R.id.song_content);
        contentError = (TextView) findViewById(R.id.song_content_error);
        editor = findViewById(R.id.song_editor);
        preview = findViewById(R.id.song_preview_scroll);
        content.setTypeface(Typeface.MONOSPACE);
        content.setHorizontallyScrolling(true);
        errors = new FormErrors(this).with("title", title).with("artist", artist).with("key", key);
        titleBar = new TitleBar(this);
        titleBar.setTitle(getString(songId == 0 ? R.string.new_song : R.string.edit_song), "");
        titleBar.setPrimary(R.string.action_save, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                save();
            }
        });
        showPreview(false);
        if (songId != 0) {
            load();
        }
    }

    @Override
    public void onLibraryChanged() {
    }

    @Override
    public void onBackPressed() {
        if (preview.getVisibility() == View.VISIBLE) {
            showPreview(false);
        } else {
            super.onBackPressed();
        }
    }

    private void showPreview(final boolean shown) {
        if (shown) {
            errors.clear();
            Keyboard.hide(content);
            SheetView sheet = (SheetView) findViewById(R.id.song_preview);
            sheet.setPreferences(new ReadingPreferences(PREVIEW_FONT_SIZE, 1, false, false, false, false));
            sheet.setBlocks(SheetParser.parseBlocks(content.getText().toString(), 0, key.text().trim()));
        }
        preview.setVisibility(shown ? View.VISIBLE : View.GONE);
        editor.setVisibility(shown ? View.GONE : View.VISIBLE);
        titleBar.setSecondary(shown ? R.string.hide_preview : R.string.show_preview, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showPreview(!shown);
            }
        });
    }

    private void load() {
        editor.setVisibility(View.INVISIBLE);
        titleBar.setBusy(true);
        remote().read(new BackgroundRunner.Task<Song>() {
            @Override
            public Song run() throws Exception {
                return app().api().fetchSong(songId);
            }
        }, new BackgroundRunner.Callback<Song>() {
            @Override
            public void onSuccess(Song song) {
                title.setText(song.title());
                artist.setText(song.artist());
                key.setText(song.key());
                content.setText(song.content());
                editor.setVisibility(View.VISIBLE);
                titleBar.setBusy(false);
            }

            @Override
            public void onFailure(Exception error) {
                toast(ErrorMessages.describe(SongFormActivity.this, error));
                finish();
            }
        });
    }

    private void save() {
        showPreview(false);
        errors.clear();
        Keyboard.hide(content);
        contentError.setVisibility(View.GONE);
        titleBar.setBusy(true);
        final String typedTitle = title.text();
        final String typedArtist = artist.text();
        final String typedKey = key.text();
        final String typedContent = content.getText().toString();
        remote().write(new BackgroundRunner.Task<Song>() {
            @Override
            public Song run() throws Exception {
                return songId == 0 ? app().api().createSong(typedTitle, typedArtist, typedKey, typedContent)
                        : app().api().updateSong(songId, typedTitle, typedArtist, typedKey, typedContent);
            }
        }, new BackgroundRunner.Callback<Song>() {
            @Override
            public void onSuccess(Song song) {
                toast(R.string.song_saved);
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onFailure(Exception error) {
                titleBar.setBusy(false);
                errors.show(error);
                showContentError(error);
            }
        });
    }

    private void showContentError(Exception error) {
        String message = error instanceof ApiException ? ((ApiException) error).fieldErrors().get(CONTENT_FIELD)
                : null;
        contentError.setText(message);
        contentError.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }
}
