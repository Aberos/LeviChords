package com.levichords.app.domain;

public final class SheetLine {
    private final LineKind kind;
    private final String text;
    private final SheetLine source;

    SheetLine(LineKind kind, String text) {
        this.kind = kind;
        this.text = text;
        this.source = this;
    }

    private SheetLine(SheetLine source, String text) {
        this.kind = source.kind;
        this.text = text;
        this.source = source.source;
    }

    SheetLine piece(String pieceText) {
        return new SheetLine(this, pieceText);
    }

    boolean comesFromSameLineAs(SheetLine other) {
        return source == other.source;
    }

    public LineKind kind() {
        return kind;
    }

    public String text() {
        return text;
    }
}
