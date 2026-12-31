package com.levichords.app.domain;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class DomainCheck {
    private static final int SEMITONES = 0;
    private static final int KEY = 1;
    private static final int EXPECTED_KEY = 2;
    private static final int TEXT = 3;
    private static final int EXPECTED_LINES = 4;
    private static final float CHARACTER_WIDTH = 0.6f;
    private static final float WIDTH = 940;
    private static final float HEIGHT = 480;

    private int checks;

    public static void main(String[] arguments) throws Exception {
        DomainCheck check = new DomainCheck();
        check.sheetsMatchTheSite(arguments[0]);
        check.semitonesStayInRange();
        check.layoutsKeepEveryLine(arguments[0]);
        check.fittedSheetStaysOnScreen();
        check.everyColumnIsOnTheFirstPage();
        check.bookKeepsChordsWithLyrics();
        check.searchIgnoresAccentsAndOrder();
        check.nextSetlistIsTheClosest();
        check.readingPointSurvivesRotation();
        check.chosenFontIsKeptByWrapping();
        check.wrappingKeepsChordsOverTheirWords();
        check.addressesAreSecure();
        System.out.println(check.checks + " verificações do domínio passaram");
    }

    private void sheetsMatchTheSite(String casesFile) throws Exception {
        for (String[] columns : cases(casesFile)) {
            int semitones = Integer.parseInt(columns[SEMITONES]);
            StringBuilder shown = new StringBuilder();
            for (SheetLine line : SheetParser.parse(unescape(columns[TEXT]), semitones, columns[KEY])) {
                shown.append(shown.length() == 0 ? "" : "\n").append(line.kind()).append(':').append(line.text());
            }
            equal(columns[EXPECTED_KEY], MusicalKey.transpose(columns[KEY], semitones));
            equal(unescape(columns[EXPECTED_LINES]), shown.toString());
        }
    }

    private void semitonesStayInRange() {
        equal(-5, Transposition.normalize(7));
        equal(6, Transposition.normalize(-6));
        equal(1, Transposition.normalize(13));
        equal(0, Transposition.normalize(0));
    }

    private void layoutsKeepEveryLine(String casesFile) throws Exception {
        for (String[] columns : cases(casesFile)) {
            List<SheetBlock> blocks = SheetParser.parseBlocks(unescape(columns[TEXT]), 0, "");
            int expected = 0;
            for (SheetBlock block : blocks) {
                expected += block.lines().size();
            }
            for (int count = 1; count <= 3; count++) {
                SheetArranger arranger = new SheetArranger(blocks, false, count, WIDTH, CHARACTER_WIDTH);
                equal(expected, arranger.flow(22).lines().size());
                equal(1, arranger.flow(22).pageCount());
                equal(expected, arranger.fit(HEIGHT).lines().size());
                equal(expected, arranger.book(22, HEIGHT).lines().size());
            }
        }
    }

    private void fittedSheetStaysOnScreen() {
        SheetArranger arranger = new SheetArranger(longSheet(6), false, 2, WIDTH, CHARACTER_WIDTH);
        SheetLayout layout = arranger.fit(HEIGHT);
        equal(true, layout.height() <= HEIGHT);
        equal(true, layout.fontSize() > ReadingPreferences.MIN_FONT_SIZE);
    }

    private void everyColumnIsOnTheFirstPage() {
        for (int verses = 1; verses <= 20; verses++) {
            for (int columns = 1; columns <= 3; columns++) {
                SheetArranger arranger = new SheetArranger(longSheet(verses), false, columns, WIDTH, CHARACTER_WIDTH);
                equal(1, arranger.fit(HEIGHT).pageCount());
                for (int size = ReadingPreferences.MIN_FONT_SIZE; size <= ReadingPreferences.MAX_FONT_SIZE; size++) {
                    equal(1, arranger.flow(size).pageCount());
                }
            }
        }
    }

    private void bookKeepsChordsWithLyrics() {
        SheetArranger arranger = new SheetArranger(longSheet(12), false, 2, WIDTH, CHARACTER_WIDTH);
        SheetLayout layout = arranger.book(22, HEIGHT);
        equal(true, layout.pageCount() > 1);
        List<PlacedLine> lines = layout.lines();
        for (int index = 0; index < lines.size(); index++) {
            PlacedLine line = lines.get(index);
            equal(true, line.top() + line.fontSize() * SheetArranger.LINE_HEIGHT <= HEIGHT + 0.1f);
            if (line.line().kind() == LineKind.CHORDS) {
                equal(line.column(), lines.get(index + 1).column());
            }
        }
    }

    private void searchIgnoresAccentsAndOrder() {
        Song song = new Song(1, "1", "Grande é o Senhor", "Ministério", "G", "G");
        Song other = new Song(2, "1", "Aclame", "", "D", "D");
        Library library = new Library(Arrays.asList(song, other), Collections.<Setlist>emptyList());
        equal(1, library.search("ministerio GRANDE").size());
        equal(2, library.search("  ").size());
        equal(0, library.search("grande xyz").size());
        equal(other, library.songs().get(0));
    }

    private void nextSetlistIsTheClosest() {
        List<SetlistItem> none = Collections.emptyList();
        Setlist past = new Setlist(1, ServiceDate.parse("2026-10-25"), "", none);
        Setlist near = new Setlist(2, ServiceDate.parse("2026-11-01"), "", none);
        Setlist far = new Setlist(3, ServiceDate.parse("2026-11-08"), "", none);
        Library library = new Library(Collections.<Song>emptyList(), Arrays.asList(far, past, near));
        equal(near, library.nextSetlist(ServiceDate.parse("2026-11-01")));
        equal(null, library.nextSetlist(ServiceDate.parse("2026-11-09")));
        equal(far, library.setlists().get(0));
    }

    private void readingPointSurvivesRotation() {
        List<SheetBlock> blocks = longSheet(12);
        SheetLayout wide = new SheetArranger(blocks, false, 1, WIDTH, CHARACTER_WIDTH).flow(30);
        SheetLayout narrow = new SheetArranger(blocks, false, 1, WIDTH / 4, CHARACTER_WIDTH).flow(30);
        for (PlacedLine line : wide.lines()) {
            PlacedLine reading = wide.firstLineFrom(line.top());
            equal(line, reading);
            PlacedLine rotated = narrow.sameLineAs(reading);
            equal(line.line(), rotated.line());
            equal(line, wide.sameLineAs(narrow.firstLineFrom(rotated.top())));
        }
        equal(null, wide.firstLineFrom(wide.height()));
        equal(null, narrow.sameLineAs(null));
    }

    private void chosenFontIsKeptByWrapping() {
        for (int columns = 1; columns <= 3; columns++) {
            SheetArranger arranger = new SheetArranger(longSheet(6), false, columns, WIDTH, CHARACTER_WIDTH);
            for (int size = ReadingPreferences.MIN_FONT_SIZE; size <= ReadingPreferences.MAX_FONT_SIZE; size++) {
                SheetArranger wrapped = arranger.wrappedFor(size);
                equal(size, wrapped.flow(size).fontSize());
                equal(size, wrapped.book(size, HEIGHT).fontSize());
                equal(1, wrapped.flow(size).pageCount());
            }
        }
        ReadingPreferences chosen = new ReadingPreferences(22, 2, false, false, false, false);
        equal(true, chosen.withLargerFont(18, 19).isWrapping());
        equal(false, chosen.withLargerFont(16, 19).isWrapping());
        equal(false, chosen.withLargerFont(18, 19).withSmallerFont(20, 19).isWrapping());
        equal(false, chosen.withLargerFont(18, 19).withNextColumns().isWrapping());
    }

    private void wrappingKeepsChordsOverTheirWords() {
        equal("G   D|Grande é|Em  C|Senhor meu", wrapped("G   D      Em  C\nGrande é   Senhor meu", 11));
        equal("G|Um|  F#m7(b5)|dois tres", wrapped("G    F#m7(b5)\nUm dois tres", 10));
        equal("abcde|fgh", wrapped("abcdefgh", 5));
        equal("G D|Em C", wrapped("G D Em C", 4));
    }

    private static String wrapped(String text, int limit) {
        StringBuilder shown = new StringBuilder();
        for (SheetBlock block : new LineWrapper(limit).wrap(SheetParser.parseBlocks(text, 0, ""))) {
            for (SheetLine line : block.lines()) {
                shown.append(shown.length() == 0 ? "" : "|").append(line.text());
            }
        }
        return shown.toString();
    }

    private void addressesAreSecure() throws InvalidAddressException {
        equal("https://exemplo.com", ServerAddress.parse(" exemplo.com/ ").url());
        equal("https://exemplo.com:8443/cifras/api/v1/sync/",
                ServerAddress.parse("https://exemplo.com:8443/cifras/").apiUrl("/sync/"));
        equal("http://192.168.0.10:8000", ServerAddress.parse("http://192.168.0.10:8000").url());
        equal(InvalidAddressException.Reason.INSECURE, refusal("http://exemplo.com"));
        equal(InvalidAddressException.Reason.INSECURE, refusal("http://10.exemplo.com"));
        equal(InvalidAddressException.Reason.INVALID, refusal("endereço inválido"));
    }

    private static InvalidAddressException.Reason refusal(String address) {
        try {
            ServerAddress.parse(address);
            return null;
        } catch (InvalidAddressException exception) {
            return exception.reason();
        }
    }

    private static List<SheetBlock> longSheet(int verses) {
        StringBuilder text = new StringBuilder();
        for (int verse = 0; verse < verses; verse++) {
            text.append("[Parte]\nG      D\nGrande é o Senhor\nEm     C\nE mui digno\n\n");
        }
        return SheetParser.parseBlocks(text.toString(), 0, "G");
    }

    private static List<String[]> cases(String file) throws Exception {
        List<String[]> cases = new ArrayList<String[]>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                cases.add(line.split("\t", -1));
            }
        } finally {
            reader.close();
        }
        return cases;
    }

    private static String unescape(String text) {
        return text.replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t");
    }

    private void equal(Object expected, Object actual) {
        checks++;
        boolean same = expected == null ? actual == null : expected.equals(actual);
        if (!same) {
            throw new AssertionError("Esperado <" + expected + ">, obtido <" + actual + ">");
        }
    }
}
