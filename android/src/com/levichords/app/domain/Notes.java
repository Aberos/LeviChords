package com.levichords.app.domain;

final class Notes {
    static final int OCTAVE = 12;

    private static final String[] SHARPS = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
    private static final String[] FLATS = {"C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B"};
    private static final String LETTERS = "CDEFGAB";
    private static final int[] LETTER_SEMITONES = {0, 2, 4, 5, 7, 9, 11};

    private Notes() {
    }

    static String transpose(String note, int semitones, boolean flats) {
        String[] scale = flats ? FLATS : SHARPS;
        return scale[wrap(indexOf(note) + semitones)];
    }

    private static int indexOf(String note) {
        int natural = LETTER_SEMITONES[LETTERS.indexOf(note.charAt(0))];
        if (note.endsWith("#")) {
            return natural + 1;
        }
        return note.endsWith("b") ? natural - 1 : natural;
    }

    private static int wrap(int position) {
        return ((position % OCTAVE) + OCTAVE) % OCTAVE;
    }
}
