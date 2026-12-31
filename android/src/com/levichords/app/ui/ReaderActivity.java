package com.levichords.app.ui;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import com.levichords.app.R;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.ReadingPreferences;
import com.levichords.app.domain.SheetBlock;
import com.levichords.app.domain.SheetParser;
import com.levichords.app.domain.SongReading;
import com.levichords.app.domain.Transposition;
import com.levichords.app.platform.BackgroundRunner;

import java.util.List;

public final class ReaderActivity extends SessionActivity
        implements ReaderToolbar.Listener, ReaderHeader.Listener, ReaderScrollView.PositionListener,
        ReaderScrollView.KeyInterceptor {
    private static final String EXTRA_SONG = "song";
    private static final String EXTRA_SETLIST = "setlist";
    private static final String EXTRA_NUMBER = "number";
    private static final int REQUEST_EDIT = 1;
    private static final String STATE_SEMITONES = "semitones";
    private static final String STATE_PAGE = "page";
    private static final String STATE_FULLSCREEN = "fullscreen";

    private SheetView sheet;
    private ReaderScrollView scroll;
    private ReaderHeader header;
    private ReaderToolbar toolbar;
    private PageTurner pages;
    private AutoScroll autoScroll;
    private View newVersion;
    private ReadingPreferences preferences;
    private SongReading reading;
    private int semitones;
    private FullscreenMode fullscreen;

    static Intent songIntent(Context context, long songId) {
        return new Intent(context, ReaderActivity.class).putExtra(EXTRA_SONG, songId);
    }

    static Intent setlistIntent(Context context, long setlistId, int number) {
        return new Intent(context, ReaderActivity.class).putExtra(EXTRA_SETLIST, setlistId)
                .putExtra(EXTRA_NUMBER, number);
    }

    @Override
    void onReady(Bundle savedInstanceState) {
        setContentView(R.layout.activity_reader);
        reading = findReading();
        if (reading == null) {
            toast(R.string.song_missing);
            finish();
            return;
        }
        preferences = app().readingPreferences().load();
        sheet = (SheetView) findViewById(R.id.reader_sheet);
        scroll = (ReaderScrollView) findViewById(R.id.reader_scroll);
        header = new ReaderHeader(this, this);
        toolbar = new ReaderToolbar(this, this);
        fullscreen = new FullscreenMode(this);
        pages = new PageTurner(scroll, sheet, preferences);
        autoScroll = new AutoScroll(scroll);
        bindActions();
        semitones = reading.plannedSemitones();
        restore(savedInstanceState);
        showSheet();
        applyPreferences();
        scroll.setPositionListener(this);
        scroll.interceptKeys(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (autoScroll != null) {
            autoScroll.restart();
        }
    }

    @Override
    protected void onPause() {
        if (autoScroll != null) {
            autoScroll.pause();
        }
        super.onPause();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQUEST_EDIT && result == RESULT_OK && reading != null) {
            openNewVersion();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (header != null) {
            header.show(reading, semitones);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (sheet != null) {
            state.putInt(STATE_SEMITONES, semitones);
            state.putInt(STATE_PAGE, sheet.page());
            state.putBoolean(STATE_FULLSCREEN, fullscreen.isActive());
        }
    }

    @Override
    public void onLibraryChanged() {
        if (reading == null) {
            return;
        }
        SongReading latest = findReading();
        if (latest == null) {
            return;
        }
        if (latest.showsTheSameAs(reading)) {
            reading = latest;
            header.show(reading, semitones);
            newVersion.setVisibility(View.GONE);
        } else {
            newVersion.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        int step = preferences.isPaging() ? pageStep(event.getKeyCode()) : 0;
        if (step != 0 && event.getAction() == KeyEvent.ACTION_DOWN) {
            pages.turn(step);
        }
        return step != 0;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        boolean intercepted = fullscreen != null && fullscreen.interceptTouch(event);
        return intercepted || super.dispatchTouchEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (fullscreen != null && fullscreen.isActive()) {
            setFullscreen(false);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onPositionChanged() {
        toolbar.showPosition(pages.page(), pages.pageCount());
    }

    @Override
    public void onFontChange(boolean larger) {
        int shown = sheet.shownFontSize();
        int largest = sheet.largestFontThatFits();
        onPreferencesChange(larger ? preferences.withLargerFont(shown, largest)
                : preferences.withSmallerFont(shown, largest));
    }

    @Override
    public void onKeyChange(int step) {
        semitones = Transposition.normalize(semitones + step);
        showSheet();
    }

    @Override
    public void onRestoreKey() {
        semitones = reading.plannedSemitones();
        showSheet();
    }

    @Override
    public void onPreferencesChange(ReadingPreferences changed) {
        boolean startedPaging = changed.isPaging() && !preferences.isPaging();
        boolean changedMode = changed.isPaging() != preferences.isPaging()
                || changed.isFitting() != preferences.isFitting() || changed.columns() != preferences.columns();
        preferences = changed;
        app().readingPreferences().save(changed);
        applyPreferences();
        if (changedMode) {
            goToStart();
        }
        if (startedPaging) {
            toast(R.string.page_hint);
        }
    }

    @Override
    public void onScrollChange() {
        autoScroll.nextLevel();
        toolbar.showScrollLevel(autoScroll.level());
    }

    @Override
    public void onThemeChange() {
        toggleTheme();
    }

    @Override
    public void onFullscreen() {
        setFullscreen(!fullscreen.isActive());
        if (fullscreen.isActive()) {
            toast(R.string.fullscreen_hint);
        }
    }

    @Override
    public void onOpenNumber(int number) {
        getIntent().putExtra(EXTRA_NUMBER, number);
        openLatest();
    }

    @Override
    public void onEndOfSetlist() {
        finish();
    }

    private void openNewVersion() {
        boolean keyWasChosen = semitones != reading.plannedSemitones();
        int chosenSemitones = semitones;
        openLatest();
        if (keyWasChosen) {
            semitones = chosenSemitones;
            showSheet();
        }
    }

    private void openLatest() {
        SongReading latest = findReading();
        if (latest == null) {
            toast(R.string.song_missing);
            finish();
            return;
        }
        reading = latest;
        semitones = reading.plannedSemitones();
        newVersion.setVisibility(View.GONE);
        showSheet();
        applyPreferences();
        goToStart();
    }

    private SongReading findReading() {
        long setlistId = getIntent().getLongExtra(EXTRA_SETLIST, 0);
        if (setlistId == 0) {
            return SongReading.alone(library(), getIntent().getLongExtra(EXTRA_SONG, 0));
        }
        return SongReading.inSetlist(library(), setlistId, getIntent().getIntExtra(EXTRA_NUMBER, 1));
    }

    private void restore(Bundle state) {
        if (state != null) {
            semitones = state.getInt(STATE_SEMITONES, semitones);
            sheet.showPageWhenReady(state.getInt(STATE_PAGE));
            setFullscreen(state.getBoolean(STATE_FULLSCREEN));
        }
    }

    private void showSheet() {
        sheet.setBlocks(SheetParser.parseBlocks(reading.song().content(), semitones, reading.song().key()));
        header.show(reading, semitones);
    }

    private void applyPreferences() {
        sheet.setPreferences(preferences);
        pages.setPreferences(preferences);
        toolbar.show(preferences, hasTabs());
        toolbar.showScrollLevel(autoScroll.level());
        toolbar.showPosition(pages.page(), pages.pageCount());
        header.showContinueButton(reading, !preferences.isBook() && !preferences.isFitting());
    }

    private boolean hasTabs() {
        List<SheetBlock> blocks = SheetParser.parseBlocks(reading.song().content(), 0, "");
        for (SheetBlock block : blocks) {
            if (block.isTab()) {
                return true;
            }
        }
        return false;
    }

    private void goToStart() {
        sheet.showPage(0);
        scroll.scrollTo(0, 0);
    }

    private static int pageStep(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_PAGE_DOWN:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_SPACE:
                return 1;
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_UP:
                return -1;
            default:
                return 0;
        }
    }

    private void setFullscreen(boolean enabled) {
        if (enabled) {
            fullscreen.enter();
        } else {
            fullscreen.exit();
        }
        toolbar.showFullscreen(enabled);
    }

    private void bindActions() {
        newVersion = findViewById(R.id.reader_new_version);
        newVersion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openNewVersion();
            }
        });
        IconView exitFullscreen = (IconView) findViewById(R.id.reader_exit_fullscreen);
        exitFullscreen.setIcon(Icon.CLOSE);
        exitFullscreen.setIconColor(getResources().getColor(R.color.muted));
        exitFullscreen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                setFullscreen(false);
            }
        });
        if (!reading.isInSetlist()) {
            bindSongActions();
        }
    }

    private void bindSongActions() {
        if (can(Permission.CHANGE_SONG)) {
            header.titleBar().setEdit(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Intent form = SongFormActivity.intent(ReaderActivity.this, reading.song().id());
                    startActivityForResult(form, REQUEST_EDIT);
                }
            });
        }
        if (can(Permission.DELETE_SONG)) {
            header.titleBar().setDelete(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmDelete();
                }
            });
        }
    }

    private void confirmDelete() {
        String question = getString(R.string.song_delete_question, reading.song().title());
        Confirmation.ask(this, question, R.string.action_delete, new Runnable() {
            @Override
            public void run() {
                delete();
            }
        });
    }

    private void delete() {
        final long songId = reading.song().id();
        remote().read(new BackgroundRunner.Task<Void>() {
            @Override
            public Void run() throws Exception {
                app().api().deleteSong(songId);
                return null;
            }
        }, new BackgroundRunner.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                toast(R.string.song_deleted);
                finish();
                app().store().sync();
            }

            @Override
            public void onFailure(Exception error) {
                toast(ErrorMessages.describe(ReaderActivity.this, error));
            }
        });
    }
}
