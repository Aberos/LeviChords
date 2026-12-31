package com.levichords.app.domain;

public final class SongReading {
    private final Song song;
    private final Setlist setlist;
    private final int number;
    private final Song nextSong;
    private final int nextSemitones;

    private SongReading(Song song, Setlist setlist, int number, Song nextSong, int nextSemitones) {
        this.song = song;
        this.setlist = setlist;
        this.number = number;
        this.nextSong = nextSong;
        this.nextSemitones = nextSemitones;
    }

    public static SongReading alone(Library library, long songId) {
        Song song = library.song(songId);
        return song == null ? null : new SongReading(song, null, 0, null, 0);
    }

    public static SongReading inSetlist(Library library, long setlistId, int number) {
        Setlist setlist = library.setlist(setlistId);
        if (setlist == null || number < 1 || number > setlist.items().size()) {
            return null;
        }
        Song song = library.song(setlist.items().get(number - 1).songId());
        if (song == null) {
            return null;
        }
        if (number == setlist.items().size()) {
            return new SongReading(song, setlist, number, null, 0);
        }
        SetlistItem next = setlist.items().get(number);
        return new SongReading(song, setlist, number, library.song(next.songId()), next.semitones());
    }

    public Song song() {
        return song;
    }

    public boolean isInSetlist() {
        return setlist != null;
    }

    public int number() {
        return number;
    }

    public int total() {
        return setlist == null ? 0 : setlist.items().size();
    }

    public boolean hasPrevious() {
        return number > 1;
    }

    public boolean hasNext() {
        return number < total();
    }

    public Song nextSong() {
        return nextSong;
    }

    public String nextKey() {
        return nextSong == null ? "" : nextSong.keyAt(nextSemitones);
    }

    public int plannedSemitones() {
        return setlist == null ? 0 : setlist.items().get(number - 1).semitones();
    }

    public boolean showsTheSameAs(SongReading other) {
        return song.id() == other.song.id() && song.version().equals(other.song.version())
                && plannedSemitones() == other.plannedSemitones();
    }
}
