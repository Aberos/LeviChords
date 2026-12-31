package com.levichords.app.platform;

import android.app.Activity;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;

public final class ImmersiveMode {
    private static final int STABLE_LAYOUT = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
    private static final int HIDDEN_SYSTEM_BARS = STABLE_LAYOUT
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
    private static final long REHIDE_DELAY_MILLISECONDS = 600;
    private static final int KEYBOARD_SHARE_OF_HEIGHT = 5;

    private final View decorView;
    private final Rect visibleArea = new Rect();
    private final Runnable hideWhenBarsAreVisible = new Runnable() {
        @Override
        public void run() {
            int covered = coveredHeight();
            boolean keyboardOpen = covered > decorView.getHeight() / KEYBOARD_SHARE_OF_HEIGHT;
            if (covered > 0 && !keyboardOpen) {
                decorView.setSystemUiVisibility(STABLE_LAYOUT);
                decorView.setSystemUiVisibility(HIDDEN_SYSTEM_BARS);
            }
        }
    };

    public ImmersiveMode(Activity activity) {
        this.decorView = activity.getWindow().getDecorView();
        decorView.setOnSystemUiVisibilityChangeListener(new View.OnSystemUiVisibilityChangeListener() {
            @Override
            public void onSystemUiVisibilityChange(int visibility) {
                scheduleHide();
            }
        });
        decorView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                scheduleHide();
            }
        });
    }

    public void apply() {
        decorView.setSystemUiVisibility(HIDDEN_SYSTEM_BARS);
        scheduleHide();
    }

    private int coveredHeight() {
        decorView.getWindowVisibleDisplayFrame(visibleArea);
        return decorView.getHeight() - visibleArea.bottom;
    }

    private void scheduleHide() {
        decorView.removeCallbacks(hideWhenBarsAreVisible);
        decorView.postDelayed(hideWhenBarsAreVisible, REHIDE_DELAY_MILLISECONDS);
    }
}
