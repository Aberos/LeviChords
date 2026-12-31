package com.levichords.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.levichords.app.domain.ReadingPreferences;

public final class ReadingPreferencesRepository {
    private static final String PREFERENCES_NAME = "reading";
    private static final String KEY_FONT_SIZE = "font_size";
    private static final String KEY_COLUMNS = "columns";
    private static final String KEY_FITTING = "fitting";
    private static final String KEY_PAGING = "paging";
    private static final String KEY_HIDING_TABS = "hiding_tabs";
    private static final String KEY_WRAPPING = "wrapping";
    private static final String KEY_LIGHT_THEME = "light_theme";

    private final SharedPreferences preferences;

    public ReadingPreferencesRepository(Context context) {
        this.preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    public ReadingPreferences load() {
        return new ReadingPreferences(
                preferences.getInt(KEY_FONT_SIZE, ReadingPreferences.DEFAULT_FONT_SIZE),
                preferences.getInt(KEY_COLUMNS, 1),
                preferences.getBoolean(KEY_FITTING, false),
                preferences.getBoolean(KEY_PAGING, false),
                preferences.getBoolean(KEY_HIDING_TABS, false),
                preferences.getBoolean(KEY_WRAPPING, false));
    }

    public void save(ReadingPreferences reading) {
        preferences.edit()
                .putInt(KEY_FONT_SIZE, reading.fontSize())
                .putInt(KEY_COLUMNS, reading.columns())
                .putBoolean(KEY_FITTING, reading.isFitting())
                .putBoolean(KEY_PAGING, reading.isPaging())
                .putBoolean(KEY_HIDING_TABS, reading.isHidingTabs())
                .putBoolean(KEY_WRAPPING, reading.isWrapping())
                .apply();
    }

    public boolean isLightTheme() {
        return preferences.getBoolean(KEY_LIGHT_THEME, false);
    }

    public void saveLightTheme(boolean light) {
        preferences.edit().putBoolean(KEY_LIGHT_THEME, light).apply();
    }
}
