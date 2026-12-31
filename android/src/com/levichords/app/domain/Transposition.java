package com.levichords.app.domain;

public final class Transposition {
    public static final int MIN = -5;
    public static final int MAX = 6;

    private Transposition() {
    }

    public static int normalize(int semitones) {
        int shifted = (semitones - MIN) % Notes.OCTAVE;
        return (shifted + Notes.OCTAVE) % Notes.OCTAVE + MIN;
    }
}
