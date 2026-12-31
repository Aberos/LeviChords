package com.levichords.app.domain;

import java.util.Collections;
import java.util.List;

public final class SheetBlock {
    private final List<SheetLine> lines;
    private final boolean tab;

    SheetBlock(List<SheetLine> lines) {
        this.lines = Collections.unmodifiableList(lines);
        this.tab = containsTab(lines);
    }

    public List<SheetLine> lines() {
        return lines;
    }

    public boolean isTab() {
        return tab;
    }

    public int longestLine() {
        int longest = 0;
        for (SheetLine line : lines) {
            longest = Math.max(longest, line.text().length());
        }
        return longest;
    }

    private static boolean containsTab(List<SheetLine> lines) {
        for (SheetLine line : lines) {
            boolean tabSection = line.kind() == LineKind.SECTION && SheetParser.isTabSection(line.text());
            if (line.kind() == LineKind.TAB || tabSection) {
                return true;
            }
        }
        return false;
    }
}
