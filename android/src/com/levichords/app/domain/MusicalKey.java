package com.levichords.app.domain;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MusicalKey {
    private static final Pattern PATTERN = Pattern.compile("^([A-G][#b]?)(m?)$");
    private static final int ROOT_GROUP = 1;
    private static final int MINOR_GROUP = 2;
    private static final Set<String> FLAT_KEYS = new HashSet<String>(Arrays.asList(
            "F", "Bb", "Eb", "Ab", "Db", "Dm", "Gm", "Cm", "Fm", "Bbm", "Ebm"));

    private MusicalKey() {
    }

    public static boolean isValid(String key) {
        return PATTERN.matcher(key).matches();
    }

    public static String transpose(String key, int semitones) {
        Matcher match = PATTERN.matcher(key);
        if (!match.matches() || semitones % Notes.OCTAVE == 0) {
            return key;
        }
        String root = match.group(ROOT_GROUP);
        String minor = match.group(MINOR_GROUP);
        String withFlats = Notes.transpose(root, semitones, true) + minor;
        return usesFlats(withFlats) ? withFlats : Notes.transpose(root, semitones, false) + minor;
    }

    static boolean usesFlats(String key) {
        return FLAT_KEYS.contains(key);
    }
}
