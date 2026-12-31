package com.levichords.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import com.levichords.app.R;
import com.levichords.app.domain.LineKind;
import com.levichords.app.domain.PlacedLine;
import com.levichords.app.domain.ReadingPreferences;
import com.levichords.app.domain.SheetArranger;
import com.levichords.app.domain.SheetBlock;
import com.levichords.app.domain.SheetLayout;

import java.util.Collections;
import java.util.List;

public final class SheetView extends View {
    private static final float REFERENCE_TEXT_SIZE = 100;
    private static final float BASELINE_SHARE = 0.95f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
    private final Rect visibleArea = new Rect();
    private final float density;
    private final float characterWidth;
    private List<SheetBlock> blocks = Collections.emptyList();
    private ReadingPreferences preferences =
            new ReadingPreferences(ReadingPreferences.DEFAULT_FONT_SIZE, 1, false, false, false, false);
    private SheetLayout layout;
    private int viewportHeight;
    private int page;
    private int scrolledDistance;
    private PlacedLine lineToReveal;

    public SheetView(Context context, AttributeSet attributes) {
        super(context, attributes);
        density = getResources().getDisplayMetrics().density;
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextSize(REFERENCE_TEXT_SIZE);
        characterWidth = paint.measureText("M") / REFERENCE_TEXT_SIZE;
    }

    void setBlocks(List<SheetBlock> newBlocks) {
        blocks = newBlocks;
        rearrange();
    }

    void setPreferences(ReadingPreferences newPreferences) {
        preferences = newPreferences;
        rearrange();
    }

    void setViewportHeight(int height) {
        if (height != viewportHeight) {
            viewportHeight = height;
            rearrange();
        }
    }

    void setScrolledDistance(int distance) {
        scrolledDistance = distance;
    }

    boolean hasLineToReveal() {
        return lineToReveal != null;
    }

    int takeRevealedDistance() {
        int distance = (int) (lineToReveal.top() * density);
        lineToReveal = null;
        return distance;
    }

    int shownFontSize() {
        return layout == null ? preferences.fontSize() : layout.fontSize();
    }

    int largestFontThatFits() {
        return arranger(getWidth() / density).largestFontThatFits();
    }

    float shownLineHeight() {
        return shownFontSize() * SheetArranger.LINE_HEIGHT * density;
    }

    int page() {
        return Math.min(page, pageCount() - 1);
    }

    int pageCount() {
        return layout == null ? 1 : layout.pageCount();
    }

    void showPage(int newPage) {
        page = Math.max(0, Math.min(newPage, pageCount() - 1));
        invalidate();
    }

    void showPageWhenReady(int newPage) {
        page = newPage;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        PlacedLine reading = lineToReveal;
        if (reading == null && layout != null && width != getWidth()) {
            reading = lineBeingRead();
        }
        layout = arrange(width / density);
        keepReadingAt(layout.sameLineAs(reading));
        setMeasuredDimension(width, (int) Math.ceil(layout.height() * density));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (layout == null) {
            return;
        }
        canvas.getClipBounds(visibleArea);
        for (PlacedLine line : layout.lines()) {
            float top = line.top() * density;
            float bottom = top + line.fontSize() * SheetArranger.LINE_HEIGHT * density;
            boolean onPage = layout.pageOf(line) == page();
            if (onPage && bottom >= visibleArea.top && top <= visibleArea.bottom) {
                drawLine(canvas, line, top);
            }
        }
    }

    private PlacedLine lineBeingRead() {
        if (preferences.isBook()) {
            return page() == 0 ? null : layout.firstLineOfPage(page());
        }
        return scrolledDistance == 0 ? null : layout.firstLineFrom(scrolledDistance / density);
    }

    private void keepReadingAt(PlacedLine line) {
        if (line == null) {
            return;
        }
        if (preferences.isBook()) {
            page = layout.pageOf(line);
        } else {
            lineToReveal = line;
        }
    }

    private SheetLayout arrange(float width) {
        SheetArranger arranger = arranger(width);
        if (preferences.isWrapping() && !preferences.isFitting()) {
            arranger = arranger.wrappedFor(preferences.fontSize());
        }
        float height = viewportHeight / density;
        if (preferences.isBook()) {
            return arranger.book(preferences.fontSize(), height);
        }
        return preferences.isFitting() ? arranger.fit(height) : arranger.flow(preferences.fontSize());
    }

    private SheetArranger arranger(float width) {
        return new SheetArranger(blocks, preferences.isHidingTabs(), preferences.columns(), width, characterWidth);
    }

    private void rearrange() {
        requestLayout();
        invalidate();
    }

    private void drawLine(Canvas canvas, PlacedLine placed, float top) {
        LineKind kind = placed.line().kind();
        float textSize = placed.fontSize() * density;
        float left = layout.leftOf(placed) * density;
        float baseline = top + textSize * BASELINE_SHARE;
        paint.setTextSize(textSize);
        paint.setColor(getResources().getColor(colorOf(kind)));
        paint.setFakeBoldText(kind == LineKind.CHORDS || kind == LineKind.SECTION);
        if (kind == LineKind.CHORDS) {
            drawAlignedWords(canvas, placed.line().text(), left, baseline, characterWidth * textSize);
        } else {
            canvas.drawText(placed.line().text(), left, baseline, paint);
        }
    }

    private void drawAlignedWords(Canvas canvas, String text, float left, float baseline, float step) {
        int start = 0;
        while (start < text.length()) {
            int end = text.indexOf(' ', start);
            end = end < 0 ? text.length() : end;
            if (end > start) {
                canvas.drawText(text, start, end, left + start * step, baseline, paint);
            }
            start = end + 1;
        }
    }

    private static int colorOf(LineKind kind) {
        switch (kind) {
            case CHORDS:
                return R.color.chords;
            case SECTION:
                return R.color.section;
            case TAB:
                return R.color.tablature;
            default:
                return R.color.text;
        }
    }
}
