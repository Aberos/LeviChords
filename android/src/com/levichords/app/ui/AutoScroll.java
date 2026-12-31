package com.levichords.app.ui;

import android.os.SystemClock;

final class AutoScroll implements Runnable {
    private static final float[] PIXELS_PER_SECOND = {0, 1000f / 120, 1000f / 70, 1000f / 35};
    private static final float MILLISECONDS_PER_SECOND = 1000;

    private final ReaderScrollView scroll;
    private final float density;
    private int level;
    private long lastStep;
    private float pending;

    AutoScroll(ReaderScrollView scroll) {
        this.scroll = scroll;
        this.density = scroll.getResources().getDisplayMetrics().density;
    }

    int level() {
        return level;
    }

    void nextLevel() {
        level = (level + 1) % PIXELS_PER_SECOND.length;
        restart();
    }

    void pause() {
        scroll.removeCallbacks(this);
    }

    void restart() {
        pause();
        if (level > 0) {
            lastStep = SystemClock.uptimeMillis();
            pending = 0;
            scroll.postOnAnimation(this);
        }
    }

    @Override
    public void run() {
        long now = SystemClock.uptimeMillis();
        pending += (now - lastStep) / MILLISECONDS_PER_SECOND * PIXELS_PER_SECOND[level] * density;
        lastStep = now;
        int pixels = (int) pending;
        if (pixels > 0) {
            pending -= pixels;
            scroll.scrollBy(0, pixels);
        }
        scroll.postOnAnimation(this);
    }
}
