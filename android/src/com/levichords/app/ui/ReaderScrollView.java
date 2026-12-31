package com.levichords.app.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.ScrollView;

public final class ReaderScrollView extends ScrollView {
    interface PositionListener {
        void onPositionChanged();
    }

    interface KeyInterceptor {
        boolean onKeyEvent(KeyEvent event);
    }

    private PositionListener positionListener;
    private KeyInterceptor keyInterceptor;

    public ReaderScrollView(Context context, AttributeSet attributes) {
        super(context, attributes);
    }

    void setPositionListener(PositionListener listener) {
        positionListener = listener;
    }

    void interceptKeys(KeyInterceptor interceptor) {
        keyInterceptor = interceptor;
        setFocusableInTouchMode(true);
        requestFocus();
    }

    int scrollableDistance() {
        return Math.max(0, content().getHeight() - getHeight());
    }

    private SheetView sheet() {
        return (SheetView) content().getChildAt(0);
    }

    ViewGroup content() {
        return (ViewGroup) getChildAt(0);
    }

    @Override
    public boolean dispatchKeyEventPreIme(KeyEvent event) {
        boolean intercepted = keyInterceptor != null && keyInterceptor.onKeyEvent(event);
        return intercepted || super.dispatchKeyEventPreIme(event);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        ViewGroup content = content();
        SheetView sheet = sheet();
        int available = MeasureSpec.getSize(heightSpec) - content.getPaddingTop() - content.getPaddingBottom();
        sheet.setViewportHeight(Math.max(0, available));
        sheet.setScrolledDistance(getScrollY());
        super.onMeasure(widthSpec, heightSpec);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (sheet().hasLineToReveal()) {
            scrollTo(0, sheet().takeRevealedDistance());
        }
        notifyPosition();
    }

    @Override
    protected void onScrollChanged(int left, int top, int oldLeft, int oldTop) {
        super.onScrollChanged(left, top, oldLeft, oldTop);
        notifyPosition();
    }

    void notifyPosition() {
        if (positionListener != null) {
            positionListener.onPositionChanged();
        }
    }
}
