package com.levichords.app.domain;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Library {
    private final Map<Long, Song> songsById = new HashMap<Long, Song>();
    private final Map<Long, String> searchTexts = new HashMap<Long, String>();
    private final List<Song> songs;
    private final List<Setlist> setlists;

    public Library(Collection<Song> songs, Collection<Setlist> setlists) {
        for (Song song : songs) {
            songsById.put(song.id(), song);
            searchTexts.put(song.id(), SearchText.simplify(song.title() + " " + song.artist()));
        }
        this.songs = sortedByTitle(songs);
        this.setlists = sortedNewestFirst(setlists);
    }

    public static Library empty() {
        return new Library(Collections.<Song>emptyList(), Collections.<Setlist>emptyList());
    }

    public List<Song> songs() {
        return songs;
    }

    public List<Setlist> setlists() {
        return setlists;
    }

    public Song song(long id) {
        return songsById.get(id);
    }

    public Setlist setlist(long id) {
        for (Setlist setlist : setlists) {
            if (setlist.id() == id) {
                return setlist;
            }
        }
        return null;
    }

    public List<Song> search(String query) {
        List<Song> found = new ArrayList<Song>();
        for (Song song : songs) {
            if (SearchText.matches(searchTexts.get(song.id()), query)) {
                found.add(song);
            }
        }
        return found;
    }

    public Setlist nextSetlist(ServiceDate day) {
        Setlist next = null;
        for (Setlist setlist : setlists) {
            if (setlist.date().compareTo(day) >= 0) {
                next = setlist;
            }
        }
        return next;
    }

    private static List<Song> sortedByTitle(Collection<Song> songs) {
        final Collator collator = Collator.getInstance(new Locale("pt", "BR"));
        List<Song> sorted = new ArrayList<Song>(songs);
        Collections.sort(sorted, new Comparator<Song>() {
            @Override
            public int compare(Song first, Song second) {
                return collator.compare(first.title(), second.title());
            }
        });
        return Collections.unmodifiableList(sorted);
    }

    private static List<Setlist> sortedNewestFirst(Collection<Setlist> setlists) {
        List<Setlist> sorted = new ArrayList<Setlist>(setlists);
        Collections.sort(sorted, new Comparator<Setlist>() {
            @Override
            public int compare(Setlist first, Setlist second) {
                int byDate = second.date().compareTo(first.date());
                return byDate != 0 ? byDate : Long.valueOf(second.id()).compareTo(first.id());
            }
        });
        return Collections.unmodifiableList(sorted);
    }
}
