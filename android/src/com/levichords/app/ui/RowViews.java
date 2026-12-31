package com.levichords.app.ui;

import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;

final class RowViews {
    private final View tile;
    private final TextView tileTop;
    private final TextView tileBottom;
    private final TextView title;
    private final TextView subtitle;
    private final TextView badge;

    RowViews(View root) {
        tile = root.findViewById(R.id.row_tile);
        tileTop = (TextView) root.findViewById(R.id.row_tile_top);
        tileBottom = (TextView) root.findViewById(R.id.row_tile_bottom);
        title = (TextView) root.findViewById(R.id.row_title);
        subtitle = (TextView) root.findViewById(R.id.row_subtitle);
        badge = (TextView) root.findViewById(R.id.row_badge);
    }

    void show(String titleText, String subtitleText, String badgeText) {
        title.setText(titleText);
        showOrHide(subtitle, subtitleText);
        showOrHide(badge, badgeText);
    }

    void showTile(String top, String bottom) {
        tileTop.setText(top);
        showOrHide(tileBottom, bottom);
    }

    void hideTile() {
        tile.setVisibility(View.GONE);
    }

    private static void showOrHide(TextView view, String text) {
        view.setText(text);
        view.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
