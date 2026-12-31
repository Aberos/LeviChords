package com.levichords.app.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Chord {
    private static final String NOTE = "[A-G][#b]?";
    private static final String SUFFIX = "(?:maj|min|dim|aug|sus|add|/[0-9]+|[mM0-9º°+#b(),\\-])*";
    private static final Pattern PATTERN = Pattern.compile(
            "^(\\(?)(" + NOTE + ")(" + SUFFIX + ")(?:/(" + NOTE + "))?(\\)?)$");
    private static final int OPEN_GROUP = 1;
    private static final int ROOT_GROUP = 2;
    private static final int SUFFIX_GROUP = 3;
    private static final int BASS_GROUP = 4;
    private static final int CLOSE_GROUP = 5;

    private Chord() {
    }

    static boolean matches(String token) {
        return PATTERN.matcher(token).matches();
    }

    static String transpose(String token, int semitones, Accidentals accidentals) {
        Matcher match = PATTERN.matcher(token);
        if (!match.matches() || semitones % Notes.OCTAVE == 0) {
            return token;
        }
        String root = match.group(ROOT_GROUP);
        boolean flats = accidentals == Accidentals.KEEP ? root.endsWith("b") : accidentals == Accidentals.FLATS;
        StringBuilder result = new StringBuilder(match.group(OPEN_GROUP))
                .append(Notes.transpose(root, semitones, flats))
                .append(match.group(SUFFIX_GROUP));
        String bass = match.group(BASS_GROUP);
        if (bass != null) {
            result.append('/').append(Notes.transpose(bass, semitones, flats));
        }
        return result.append(match.group(CLOSE_GROUP)).toString();
    }

    enum Accidentals {
        KEEP,
        FLATS,
        SHARPS
    }
}
