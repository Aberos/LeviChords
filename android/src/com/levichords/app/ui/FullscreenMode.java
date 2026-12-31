package com.levichords.app.ui;

import android.app.Activity;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.levichords.app.R;

final class FullscreenMode {
    private static final int SYSTEM_BAR_DP = 48;
    private static final long MENU_MILLISECONDS = 8000;

    private final FrameLayout frame;
    private final LinearLayout column;
    private final View header;
    private final View menu;
    private final View exitButton;
    private final int systemBarHeight;
    private final int touchSlop;
    private final Runnable hideMenu = new Runnable() {
        @Override
        public void run() {
            menu.setVisibility(View.GONE);
        }
    };

    private boolean active;
    private boolean pulling;
    private boolean ignoringGesture;
    private float pulledFrom;

    FullscreenMode(Activity activity) {
        frame = (FrameLayout) activity.findViewById(R.id.reader_frame);
        column = (LinearLayout) activity.findViewById(R.id.reader_column);
        header = activity.findViewById(R.id.reader_header);
        menu = activity.findViewById(R.id.reader_toolbar);
        exitButton = activity.findViewById(R.id.reader_exit_fullscreen);
        systemBarHeight = (int) (SYSTEM_BAR_DP * activity.getResources().getDisplayMetrics().density);
        touchSlop = ViewConfiguration.get(activity).getScaledTouchSlop();
    }

    boolean isActive() {
        return active;
    }

    void enter() {
        if (active) {
            return;
        }
        active = true;
        header.setVisibility(View.GONE);
        exitButton.setVisibility(View.VISIBLE);
        column.removeView(menu);
        menu.setVisibility(View.GONE);
        growMenuBottom(systemBarHeight);
        frame.addView(menu, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    void exit() {
        if (!active) {
            return;
        }
        active = false;
        menu.removeCallbacks(hideMenu);
        frame.removeView(menu);
        growMenuBottom(-systemBarHeight);
        column.addView(menu, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        menu.setVisibility(View.VISIBLE);
        header.setVisibility(View.VISIBLE);
        exitButton.setVisibility(View.GONE);
    }

    boolean interceptTouch(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            startGesture(event.getY());
        } else if (pulling && pulledFrom - event.getY() > touchSlop) {
            pulling = false;
            ignoringGesture = true;
            showMenu();
            cancelTouchBelow(event);
        }
        return ignoringGesture;
    }

    private void startGesture(float y) {
        boolean menuOpen = active && menu.getVisibility() == View.VISIBLE;
        pulledFrom = y;
        ignoringGesture = menuOpen && y < menu.getTop();
        pulling = active && !menuOpen && y >= frame.getHeight() - systemBarHeight;
        if (ignoringGesture) {
            hideMenu.run();
        } else if (menuOpen) {
            keepMenuOpen();
        }
    }

    private void growMenuBottom(int extra) {
        menu.setPadding(menu.getPaddingLeft(), menu.getPaddingTop(), menu.getPaddingRight(),
                menu.getPaddingBottom() + extra);
    }

    private void showMenu() {
        menu.setVisibility(View.VISIBLE);
        keepMenuOpen();
    }

    private void keepMenuOpen() {
        menu.removeCallbacks(hideMenu);
        menu.postDelayed(hideMenu, MENU_MILLISECONDS);
    }

    private void cancelTouchBelow(MotionEvent event) {
        MotionEvent cancellation = MotionEvent.obtain(event);
        cancellation.setAction(MotionEvent.ACTION_CANCEL);
        frame.dispatchTouchEvent(cancellation);
        cancellation.recycle();
    }
}
