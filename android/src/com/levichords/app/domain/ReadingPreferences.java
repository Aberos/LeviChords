package com.levichords.app.domain;

public final class ReadingPreferences {
    public static final int MIN_FONT_SIZE = 10;
    public static final int MAX_FONT_SIZE = 48;
    public static final int DEFAULT_FONT_SIZE = 22;

    private static final int FONT_STEP = 2;
    private static final int MAX_COLUMNS = 3;

    private final int fontSize;
    private final int columns;
    private final boolean fitting;
    private final boolean paging;
    private final boolean hidingTabs;
    private final boolean wrapping;

    public ReadingPreferences(int fontSize, int columns, boolean fitting, boolean paging, boolean hidingTabs,
                              boolean wrapping) {
        this.fontSize = Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, fontSize));
        this.columns = Math.max(1, Math.min(MAX_COLUMNS, columns));
        this.fitting = fitting;
        this.paging = paging;
        this.hidingTabs = hidingTabs;
        this.wrapping = wrapping;
    }

    public int fontSize() {
        return fontSize;
    }

    public int columns() {
        return columns;
    }

    public boolean isFitting() {
        return fitting;
    }

    public boolean isPaging() {
        return paging;
    }

    public boolean isHidingTabs() {
        return hidingTabs;
    }

    public boolean isWrapping() {
        return wrapping;
    }

    public boolean isBook() {
        return paging && columns > 1;
    }

    public ReadingPreferences withLargerFont(int shownSize, int largestThatFits) {
        return withFont(shownSize + FONT_STEP, largestThatFits);
    }

    public ReadingPreferences withSmallerFont(int shownSize, int largestThatFits) {
        return withFont(shownSize - FONT_STEP, largestThatFits);
    }

    public ReadingPreferences withNextColumns() {
        return new ReadingPreferences(fontSize, columns % MAX_COLUMNS + 1, fitting, paging, hidingTabs, false);
    }

    public ReadingPreferences withFittingToggled() {
        return new ReadingPreferences(fontSize, columns, !fitting, paging && fitting, hidingTabs, wrapping);
    }

    public ReadingPreferences withPagingToggled() {
        return new ReadingPreferences(fontSize, columns, fitting && paging, !paging, hidingTabs, wrapping);
    }

    public ReadingPreferences withTabsToggled() {
        return new ReadingPreferences(fontSize, columns, fitting, paging, !hidingTabs, wrapping);
    }

    private ReadingPreferences withFont(int size, int largestThatFits) {
        return new ReadingPreferences(size, columns, false, paging, hidingTabs, size > largestThatFits);
    }
}
