package com.levichords.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.levichords.app.domain.Library;
import com.levichords.app.domain.ServiceDate;
import com.levichords.app.domain.Setlist;
import com.levichords.app.domain.SetlistItem;
import com.levichords.app.domain.Song;

import java.util.ArrayList;
import java.util.List;

public final class LibraryDatabase extends SQLiteOpenHelper {
    private static final String FILE_NAME = "library.db";
    private static final int VERSION = 1;
    private static final String SONGS = "songs";
    private static final String SETLISTS = "setlists";
    private static final String ITEMS = "setlist_items";

    public LibraryDatabase(Context context) {
        super(context, FILE_NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE songs (id INTEGER PRIMARY KEY, version TEXT NOT NULL, title TEXT NOT NULL, "
                + "artist TEXT NOT NULL, song_key TEXT NOT NULL, content TEXT NOT NULL)");
        database.execSQL("CREATE TABLE setlists (id INTEGER PRIMARY KEY, date TEXT NOT NULL, "
                + "description TEXT NOT NULL)");
        database.execSQL("CREATE TABLE setlist_items (setlist_id INTEGER NOT NULL, position INTEGER NOT NULL, "
                + "song_id INTEGER NOT NULL, semitones INTEGER NOT NULL, PRIMARY KEY (setlist_id, position))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        database.execSQL("DROP TABLE IF EXISTS songs");
        database.execSQL("DROP TABLE IF EXISTS setlists");
        database.execSQL("DROP TABLE IF EXISTS setlist_items");
        onCreate(database);
    }

    public Library load() {
        SQLiteDatabase database = getReadableDatabase();
        return new Library(loadSongs(database), loadSetlists(database));
    }

    public void apply(SyncManifest manifest, List<Song> downloaded, List<Long> removed) {
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            for (Long id : removed) {
                database.delete(SONGS, "id = ?", new String[]{String.valueOf(id)});
            }
            for (Song song : downloaded) {
                database.insertWithOnConflict(SONGS, null, values(song), SQLiteDatabase.CONFLICT_REPLACE);
            }
            replaceSetlists(database, manifest.setlists());
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    public void clear() {
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            database.delete(SONGS, null, null);
            database.delete(SETLISTS, null, null);
            database.delete(ITEMS, null, null);
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    private static void replaceSetlists(SQLiteDatabase database, List<Setlist> setlists) {
        database.delete(SETLISTS, null, null);
        database.delete(ITEMS, null, null);
        for (Setlist setlist : setlists) {
            ContentValues header = new ContentValues();
            header.put("id", setlist.id());
            header.put("date", setlist.date().iso());
            header.put("description", setlist.description());
            database.insertOrThrow(SETLISTS, null, header);
            insertItems(database, setlist);
        }
    }

    private static void insertItems(SQLiteDatabase database, Setlist setlist) {
        for (int position = 0; position < setlist.items().size(); position++) {
            SetlistItem item = setlist.items().get(position);
            ContentValues row = new ContentValues();
            row.put("setlist_id", setlist.id());
            row.put("position", position);
            row.put("song_id", item.songId());
            row.put("semitones", item.semitones());
            database.insertOrThrow(ITEMS, null, row);
        }
    }

    private static ContentValues values(Song song) {
        ContentValues row = new ContentValues();
        row.put("id", song.id());
        row.put("version", song.version());
        row.put("title", song.title());
        row.put("artist", song.artist());
        row.put("song_key", song.key());
        row.put("content", song.content());
        return row;
    }

    private static List<Song> loadSongs(SQLiteDatabase database) {
        List<Song> songs = new ArrayList<Song>();
        Cursor rows = database.rawQuery("SELECT id, version, title, artist, song_key, content FROM songs", null);
        try {
            while (rows.moveToNext()) {
                int column = 0;
                songs.add(new Song(rows.getLong(column++), rows.getString(column++), rows.getString(column++),
                        rows.getString(column++), rows.getString(column++), rows.getString(column)));
            }
        } finally {
            rows.close();
        }
        return songs;
    }

    private static List<Setlist> loadSetlists(SQLiteDatabase database) {
        List<Setlist> setlists = new ArrayList<Setlist>();
        Cursor rows = database.rawQuery("SELECT id, date, description FROM setlists", null);
        try {
            while (rows.moveToNext()) {
                int column = 0;
                long id = rows.getLong(column++);
                ServiceDate date = ServiceDate.parse(rows.getString(column++));
                setlists.add(new Setlist(id, date, rows.getString(column), loadItems(database, id)));
            }
        } finally {
            rows.close();
        }
        return setlists;
    }

    private static List<SetlistItem> loadItems(SQLiteDatabase database, long setlistId) {
        List<SetlistItem> items = new ArrayList<SetlistItem>();
        Cursor rows = database.rawQuery("SELECT song_id, semitones FROM setlist_items WHERE setlist_id = ? "
                + "ORDER BY position", new String[]{String.valueOf(setlistId)});
        try {
            while (rows.moveToNext()) {
                int column = 0;
                items.add(new SetlistItem(rows.getLong(column++), rows.getInt(column)));
            }
        } finally {
            rows.close();
        }
        return items;
    }
}
