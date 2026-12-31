package com.levichords.app.domain;

public final class Song {
    private final long id;
    private final String version;
    private final String title;
    private final String artist;
    private final String key;
    private final String content;

    public Song(long id, String version, String title, String artist, String key, String content) {
        this.id = id;
        this.version = version;
        this.title = title;
        this.artist = artist;
        this.key = key;
        this.content = content;
    }

    public long id() {
        return id;
    }

    public String version() {
        return version;
    }

    public String title() {
        return title;
    }

    public String artist() {
        return artist;
    }

    public String key() {
        return key;
    }

    public String content() {
        return content;
    }

    public String keyAt(int semitones) {
        return MusicalKey.transpose(key, semitones);
    }

    public String fullTitle() {
        return artist.isEmpty() ? title : title + " (" + artist + ")";
    }
}
