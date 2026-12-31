package com.levichords.app.domain;

public final class SetlistItem {
    private static final int HASH_MULTIPLIER = 31;

    private final long songId;
    private final int semitones;

    public SetlistItem(long songId, int semitones) {
        this.songId = songId;
        this.semitones = semitones;
    }

    public long songId() {
        return songId;
    }

    public int semitones() {
        return semitones;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof SetlistItem)) {
            return false;
        }
        SetlistItem item = (SetlistItem) other;
        return songId == item.songId && semitones == item.semitones;
    }

    @Override
    public int hashCode() {
        return (int) songId * HASH_MULTIPLIER + semitones;
    }
}
