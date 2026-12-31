package com.levichords.app.ui;

import android.view.MotionEvent;
import android.view.View;

import com.levichords.app.domain.ReadingPreferences;

final class PageTurner {
    private static final int OVERLAP_LINES = 2;
    private static final int BACK_SHARE_OF_WIDTH = 3;
    private static final float ROUNDING_TOLERANCE = 0.05f;

    private final ReaderScrollView scroll;
    private final SheetView sheet;
    private ReadingPreferences preferences;
    private float touchedAt;

    PageTurner(ReaderScrollView scroll, SheetView sheet, ReadingPreferences preferences) {
        this.scroll = scroll;
        this.sheet = sheet;
        this.preferences = preferences;
        listenToTouches();
    }

    void setPreferences(ReadingPreferences newPreferences) {
        preferences = newPreferences;
    }

    void turn(int step) {
        if (preferences.isBook()) {
            sheet.showPage(sheet.page() + step);
            scroll.notifyPosition();
        } else {
            scroll.scrollBy(0, (int) (step * stepHeight()));
        }
    }

    int page() {
        if (preferences.isBook()) {
            return sheet.page() + 1;
        }
        return Math.min(Math.round(scroll.getScrollY() / stepHeight()) + 1, pageCount());
    }

    int pageCount() {
        if (preferences.isBook()) {
            return sheet.pageCount();
        }
        double pages = Math.ceil(scroll.scrollableDistance() / stepHeight() - ROUNDING_TOLERANCE);
        return Math.max(1, (int) pages + 1);
    }

    private float stepHeight() {
        return Math.max(1, scroll.getHeight() - OVERLAP_LINES * sheet.shownLineHeight());
    }

    private void listenToTouches() {
        scroll.content().setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                touchedAt = event.getX();
                return false;
            }
        });
        scroll.content().setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (preferences.isPaging()) {
                    turn(touchedAt < view.getWidth() / BACK_SHARE_OF_WIDTH ? -1 : 1);
                }
            }
        });
    }
}
