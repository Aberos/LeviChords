package com.levichords.app.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class LineWrapper {
    private final int limit;

    LineWrapper(int limit) {
        this.limit = Math.max(1, limit);
    }

    List<SheetBlock> wrap(List<SheetBlock> blocks) {
        List<SheetBlock> wrapped = new ArrayList<SheetBlock>();
        for (SheetBlock block : blocks) {
            wrapped.add(block.isTab() || block.longestLine() <= limit ? block : wrap(block));
        }
        return wrapped;
    }

    private SheetBlock wrap(SheetBlock block) {
        List<SheetLine> lines = block.lines();
        List<SheetLine> pieces = new ArrayList<SheetLine>();
        int index = 0;
        while (index < lines.size()) {
            int end = hasLyricsBelow(lines, index) ? index + 2 : index + 1;
            split(lines.subList(index, end), pieces);
            index = end;
        }
        return new SheetBlock(pieces);
    }

    private void split(List<SheetLine> together, List<SheetLine> pieces) {
        int length = longest(together);
        int start = 0;
        while (length - start > limit) {
            int cut = cutAfter(together, start);
            addPieces(together, start, cut, pieces);
            start = skipSpaces(together, cut, length);
        }
        addPieces(together, start, length, pieces);
    }

    private int cutAfter(List<SheetLine> together, int start) {
        for (int cut = start + limit; cut > start; cut--) {
            if (canCut(together, cut)) {
                return cut;
            }
        }
        List<SheetLine> upperLine = Collections.singletonList(together.get(0));
        for (int cut = start + limit; cut > start; cut--) {
            if (canCut(upperLine, cut)) {
                return cut;
            }
        }
        return start + limit;
    }

    private static boolean canCut(List<SheetLine> together, int cut) {
        for (SheetLine line : together) {
            if (!isSpace(line, cut) && !isSpace(line, cut - 1)) {
                return false;
            }
        }
        return true;
    }

    private static int skipSpaces(List<SheetLine> together, int start, int length) {
        int position = start;
        while (position < length && isBlank(together, position, position + 1)) {
            position++;
        }
        return position;
    }

    private static void addPieces(List<SheetLine> together, int start, int end, List<SheetLine> pieces) {
        for (SheetLine line : together) {
            if (!isBlank(Collections.singletonList(line), start, end)) {
                String text = line.text();
                pieces.add(line.piece(trimEnd(text.substring(start, Math.min(end, text.length())))));
            }
        }
    }

    private static String trimEnd(String text) {
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == ' ') {
            end--;
        }
        return text.substring(0, end);
    }

    private static boolean isBlank(List<SheetLine> together, int start, int end) {
        for (SheetLine line : together) {
            for (int position = start; position < end; position++) {
                if (!isSpace(line, position)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isSpace(SheetLine line, int position) {
        return position >= line.text().length() || line.text().charAt(position) == ' ';
    }

    private static boolean hasLyricsBelow(List<SheetLine> lines, int index) {
        return index + 1 < lines.size() && lines.get(index).kind() == LineKind.CHORDS
                && lines.get(index + 1).kind() == LineKind.LYRICS;
    }

    private static int longest(List<SheetLine> lines) {
        int longest = 0;
        for (SheetLine line : lines) {
            longest = Math.max(longest, line.text().length());
        }
        return longest;
    }
}
