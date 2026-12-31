package com.levichords.app.ui;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.domain.ReadingPreferences;

final class ReaderToolbar implements View.OnClickListener {
    interface Listener {
        void onFontChange(boolean larger);

        void onKeyChange(int step);

        void onPreferencesChange(ReadingPreferences changed);

        void onScrollChange();

        void onThemeChange();

        void onFullscreen();
    }

    private static final int[] BUTTONS = {R.id.tool_font_down, R.id.tool_font_up, R.id.tool_key_down,
            R.id.tool_key_up, R.id.tool_pages, R.id.tool_fit, R.id.tool_columns, R.id.tool_tabs, R.id.tool_scroll,
            R.id.tool_theme, R.id.tool_fullscreen};

    private final Activity activity;
    private final Listener listener;
    private ReadingPreferences preferences;

    ReaderToolbar(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        for (int id : BUTTONS) {
            activity.findViewById(id).setOnClickListener(this);
        }
    }

    void show(ReadingPreferences shown, boolean hasTabs) {
        preferences = shown;
        button(R.id.tool_fit).setSelected(shown.isFitting());
        button(R.id.tool_tabs).setSelected(shown.isHidingTabs());
        button(R.id.tool_tabs).setVisibility(hasTabs ? View.VISIBLE : View.GONE);
        button(R.id.tool_columns).setText(activity.getResources().getQuantityString(R.plurals.columns,
                shown.columns(), shown.columns()));
        button(R.id.tool_pages).setSelected(shown.isPaging());
    }

    void showPosition(int page, int pageCount) {
        String text = preferences.isPaging() ? activity.getString(R.string.tool_page_position, page, pageCount)
                : activity.getString(R.string.tool_pages);
        if (!text.contentEquals(button(R.id.tool_pages).getText())) {
            button(R.id.tool_pages).setText(text);
        }
    }

    void showFullscreen(boolean fullscreen) {
        button(R.id.tool_fullscreen).setText(fullscreen ? R.string.tool_exit_fullscreen : R.string.tool_fullscreen);
    }

    void showScrollLevel(int level) {
        button(R.id.tool_scroll).setSelected(level > 0);
        button(R.id.tool_scroll).setText(level > 0 ? activity.getString(R.string.tool_scroll_level, level)
                : activity.getString(R.string.tool_scroll));
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.tool_font_down || id == R.id.tool_font_up) {
            listener.onFontChange(id == R.id.tool_font_up);
        } else if (id == R.id.tool_key_down || id == R.id.tool_key_up) {
            listener.onKeyChange(id == R.id.tool_key_up ? 1 : -1);
        } else if (id == R.id.tool_pages) {
            listener.onPreferencesChange(preferences.withPagingToggled());
        } else if (id == R.id.tool_fit) {
            listener.onPreferencesChange(preferences.withFittingToggled());
        } else if (id == R.id.tool_columns) {
            listener.onPreferencesChange(preferences.withNextColumns());
        } else if (id == R.id.tool_tabs) {
            listener.onPreferencesChange(preferences.withTabsToggled());
        } else if (id == R.id.tool_scroll) {
            listener.onScrollChange();
        } else if (id == R.id.tool_theme) {
            listener.onThemeChange();
        } else if (id == R.id.tool_fullscreen) {
            listener.onFullscreen();
        }
    }

    private TextView button(int id) {
        return (TextView) activity.findViewById(id);
    }
}
