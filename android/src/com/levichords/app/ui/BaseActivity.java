package com.levichords.app.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.Toast;

import com.levichords.app.LeviChordsApplication;
import com.levichords.app.platform.ImmersiveMode;

abstract class BaseActivity extends Activity {
    private static final float INHERITED_FONT_SCALE = 0;

    private ImmersiveMode immersiveMode;
    private boolean lightTheme;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        lightTheme = LeviChordsApplication.from(base).readingPreferences().isLightTheme();
        Configuration theme = new Configuration();
        theme.fontScale = INHERITED_FONT_SCALE;
        theme.uiMode = lightTheme ? Configuration.UI_MODE_NIGHT_NO : Configuration.UI_MODE_NIGHT_YES;
        applyOverrideConfiguration(theme);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        immersiveMode = new ImmersiveMode(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (lightTheme != app().readingPreferences().isLightTheme()) {
            recreateAfterResuming();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        immersiveMode.apply();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            immersiveMode.apply();
        }
    }

    final LeviChordsApplication app() {
        return LeviChordsApplication.from(this);
    }

    final void toggleTheme() {
        app().readingPreferences().saveLightTheme(!lightTheme);
        recreate();
    }

    private void recreateAfterResuming() {
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) {
                    recreate();
                }
            }
        });
    }

    final void toast(int messageId) {
        toast(getString(messageId));
    }

    final void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
