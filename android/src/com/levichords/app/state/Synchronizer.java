package com.levichords.app.state;

import com.levichords.app.data.ApiException;
import com.levichords.app.data.LeviChordsApi;
import com.levichords.app.data.LibraryDatabase;
import com.levichords.app.data.SessionRepository;
import com.levichords.app.data.SyncManifest;
import com.levichords.app.domain.Library;
import com.levichords.app.domain.Song;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class Synchronizer {
    private final LeviChordsApi api;
    private final LibraryDatabase database;
    private final SessionRepository session;

    Synchronizer(LeviChordsApi api, LibraryDatabase database, SessionRepository session) {
        this.api = api;
        this.database = database;
        this.session = session;
    }

    Library synchronize(Library current) throws ApiException {
        String token = session.token();
        SyncManifest manifest = api.fetchManifest();
        List<Song> downloaded = download(outdatedSongs(current, manifest.songVersions()));
        List<Long> removed = removedSongs(current, manifest.songVersions());
        if (token == null || !token.equals(session.token())) {
            return current;
        }
        database.apply(manifest, downloaded, removed);
        session.saveProfile(manifest.profile());
        session.saveSyncedAt(System.currentTimeMillis());
        return database.load();
    }

    private List<Song> download(List<Long> ids) throws ApiException {
        List<Song> songs = new ArrayList<Song>();
        for (int start = 0; start < ids.size(); start += LeviChordsApi.MAX_SONGS_PER_REQUEST) {
            int end = Math.min(ids.size(), start + LeviChordsApi.MAX_SONGS_PER_REQUEST);
            songs.addAll(api.fetchSongs(ids.subList(start, end)));
        }
        return songs;
    }

    private static List<Long> outdatedSongs(Library current, Map<Long, String> versions) {
        List<Long> outdated = new ArrayList<Long>();
        for (Map.Entry<Long, String> entry : versions.entrySet()) {
            Song local = current.song(entry.getKey());
            if (local == null || !local.version().equals(entry.getValue())) {
                outdated.add(entry.getKey());
            }
        }
        return outdated;
    }

    private static List<Long> removedSongs(Library current, Map<Long, String> versions) {
        List<Long> removed = new ArrayList<Long>();
        for (Song song : current.songs()) {
            if (!versions.containsKey(song.id())) {
                removed.add(song.id());
            }
        }
        return removed;
    }
}
