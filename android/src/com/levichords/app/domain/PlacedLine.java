package com.levichords.app.domain;

public final class PlacedLine {
    private final SheetLine line;
    private final int column;
    private final float top;
    private final float fontSize;

    PlacedLine(SheetLine line, int column, float top, float fontSize) {
        this.line = line;
        this.column = column;
        this.top = top;
        this.fontSize = fontSize;
    }

    public SheetLine line() {
        return line;
    }

    public int column() {
        return column;
    }

    public float top() {
        return top;
    }

    public float fontSize() {
        return fontSize;
    }
}
