package com.levichords.app.domain;

import java.util.Collections;
import java.util.List;

public final class SheetLayout {
    private final List<PlacedLine> lines;
    private final int fontSize;
    private final int columnsPerPage;
    private final int usedColumns;
    private final float columnDistance;
    private final float height;

    SheetLayout(List<PlacedLine> lines, int fontSize, int columnsPerPage, int usedColumns, float columnDistance,
                float height) {
        this.lines = Collections.unmodifiableList(lines);
        this.fontSize = fontSize;
        this.columnsPerPage = columnsPerPage;
        this.usedColumns = usedColumns;
        this.columnDistance = columnDistance;
        this.height = height;
    }

    public List<PlacedLine> lines() {
        return lines;
    }

    public int fontSize() {
        return fontSize;
    }

    public float height() {
        return height;
    }

    public int pageCount() {
        return Math.max(1, (usedColumns + columnsPerPage - 1) / columnsPerPage);
    }

    public int pageOf(PlacedLine line) {
        return line.column() / columnsPerPage;
    }

    public PlacedLine firstLineFrom(float top) {
        for (PlacedLine line : lines) {
            if (line.top() + line.fontSize() * SheetArranger.LINE_HEIGHT / 2 > top) {
                return line;
            }
        }
        return null;
    }

    public PlacedLine firstLineOfPage(int page) {
        for (PlacedLine line : lines) {
            if (pageOf(line) == page) {
                return line;
            }
        }
        return null;
    }

    public PlacedLine sameLineAs(PlacedLine other) {
        for (PlacedLine line : lines) {
            if (other != null && line.line().comesFromSameLineAs(other.line())) {
                return line;
            }
        }
        return null;
    }

    public float leftOf(PlacedLine line) {
        return line.column() % columnsPerPage * columnDistance;
    }
}
