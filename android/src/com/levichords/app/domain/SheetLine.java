package com.levichords.app.domain;

public final class SheetLine {
    private final LineKind kind;
    private final String text;

    SheetLine(LineKind kind, String text) {
        this.kind = kind;
        this.text = text;
    }

    public LineKind kind() {
        return kind;
    }

    public String text() {
        return text;
    }
}
