package com.levichords.app.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SheetParser {
    private static final Pattern SECTION = Pattern.compile("^\\s*\\[[^\\]]+\\]\\s*$");
    private static final Pattern TAB = Pattern.compile("^\\s*[A-Ga-g][#b]?\\|.*-{3,}");
    private static final Pattern TAB_SECTION = Pattern.compile("^\\s*\\[\\s*tab\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TOKEN = Pattern.compile("\\[[^\\]]*\\]|\\S+");
    private static final Pattern AUXILIARY = Pattern.compile(
            "^(?:\\[[^\\]]*\\]|\\|+|\\(?(?:\\d+x|x\\d+)\\)?|-+|\\.+|%|[()/]|\\p{L}+:)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern LINE_BREAK = Pattern.compile("\r\n|[\n\r\u000B\f\u001C\u001D\u001E\u0085\u2028\u2029]");
    private static final Pattern INVISIBLE_CHARACTERS = Pattern.compile("[\u200B\u200C\u200D\u2060\uFEFF]");
    private static final Pattern SPECIAL_SPACES = Pattern.compile("[\u00A0\u2002\u2003\u2007\u2009\u202F]");
    private static final int TAB_STOP = 4;

    private SheetParser() {
    }

    public static List<SheetBlock> parseBlocks(String text, int semitones, String key) {
        List<SheetBlock> blocks = new ArrayList<SheetBlock>();
        List<SheetLine> current = new ArrayList<SheetLine>();
        for (SheetLine line : parse(text, semitones, key)) {
            if (line.kind() != LineKind.BLANK) {
                current.add(line);
            } else if (!current.isEmpty()) {
                blocks.add(new SheetBlock(current));
                current = new ArrayList<SheetLine>();
            }
        }
        if (!current.isEmpty()) {
            blocks.add(new SheetBlock(current));
        }
        return blocks;
    }

    static List<SheetLine> parse(String text, int semitones, String key) {
        Chord.Accidentals accidentals = accidentalsFor(key, semitones);
        List<SheetLine> lines = new ArrayList<SheetLine>();
        for (String raw : splitLines(clean(text))) {
            String content = trimEnd(expandTabs(raw));
            LineKind kind = classify(content);
            if (kind == LineKind.CHORDS) {
                content = transposeLine(content, semitones, accidentals);
            }
            lines.add(new SheetLine(kind, content));
        }
        return lines;
    }

    static boolean isTabSection(String line) {
        return TAB_SECTION.matcher(line).find();
    }

    private static Chord.Accidentals accidentalsFor(String key, int semitones) {
        if (!MusicalKey.isValid(key)) {
            return Chord.Accidentals.KEEP;
        }
        boolean flats = MusicalKey.usesFlats(MusicalKey.transpose(key, semitones));
        return flats ? Chord.Accidentals.FLATS : Chord.Accidentals.SHARPS;
    }

    private static LineKind classify(String line) {
        if (line.trim().isEmpty()) {
            return LineKind.BLANK;
        }
        if (SECTION.matcher(line).find()) {
            return LineKind.SECTION;
        }
        if (TAB.matcher(line).find()) {
            return LineKind.TAB;
        }
        return hasOnlyChords(line) ? LineKind.CHORDS : LineKind.LYRICS;
    }

    private static boolean hasOnlyChords(String line) {
        boolean hasChord = false;
        Matcher tokens = TOKEN.matcher(line);
        while (tokens.find()) {
            String token = tokens.group();
            if (Chord.matches(token)) {
                hasChord = true;
            } else if (!AUXILIARY.matcher(token).matches()) {
                return false;
            }
        }
        return hasChord;
    }

    private static String transposeLine(String line, int semitones, Chord.Accidentals accidentals) {
        StringBuilder result = new StringBuilder();
        Matcher tokens = TOKEN.matcher(line);
        while (tokens.find()) {
            if (result.length() >= tokens.start() && result.length() > 0) {
                result.append(' ');
            }
            while (result.length() < tokens.start()) {
                result.append(' ');
            }
            result.append(Chord.transpose(tokens.group(), semitones, accidentals));
        }
        return result.toString();
    }

    private static String clean(String text) {
        String visible = INVISIBLE_CHARACTERS.matcher(text).replaceAll("");
        return SPECIAL_SPACES.matcher(visible).replaceAll(" ");
    }

    private static String[] splitLines(String text) {
        return LINE_BREAK.split(text);
    }

    private static String expandTabs(String line) {
        if (line.indexOf('\t') < 0) {
            return line;
        }
        StringBuilder expanded = new StringBuilder();
        for (char character : line.toCharArray()) {
            if (character != '\t') {
                expanded.append(character);
                continue;
            }
            int spaces = TAB_STOP - expanded.length() % TAB_STOP;
            for (int count = 0; count < spaces; count++) {
                expanded.append(' ');
            }
        }
        return expanded.toString();
    }

    private static String trimEnd(String line) {
        int end = line.length();
        while (end > 0 && Character.isWhitespace(line.charAt(end - 1))) {
            end--;
        }
        return line.substring(0, end);
    }
}
