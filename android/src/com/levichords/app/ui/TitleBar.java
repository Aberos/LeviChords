package com.levichords.app.ui;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;

final class TitleBar {
    private final Activity activity;
    private final TextView title;
    private final TextView detail;
    private final TextView primary;
    private final TextView secondary;

    TitleBar(final Activity activity) {
        this.activity = activity;
        title = (TextView) activity.findViewById(R.id.title_text);
        detail = (TextView) activity.findViewById(R.id.title_detail);
        primary = (TextView) activity.findViewById(R.id.title_primary);
        secondary = (TextView) activity.findViewById(R.id.title_secondary);
        showIcon(R.id.title_back, Icon.BACK, R.color.text, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.finish();
            }
        });
    }

    void setTitle(String text, String detailText) {
        title.setText(text);
        detail.setText(detailText);
        detail.setVisibility(detailText.isEmpty() ? View.GONE : View.VISIBLE);
    }

    void setPrimary(int textId, View.OnClickListener action) {
        show(primary, textId, action);
    }

    void setSecondary(int textId, View.OnClickListener action) {
        show(secondary, textId, action);
    }

    void setBusy(boolean busy) {
        primary.setEnabled(!busy);
    }

    void setEdit(View.OnClickListener action) {
        showIcon(R.id.title_edit, Icon.EDIT, R.color.muted, action);
    }

    void setDelete(View.OnClickListener action) {
        showIcon(R.id.title_delete, Icon.DELETE, R.color.danger, action);
    }

    private void showIcon(int viewId, Icon icon, int color, View.OnClickListener action) {
        IconView button = (IconView) activity.findViewById(viewId);
        button.show(icon, color);
        button.setOnClickListener(action);
    }

    private static void show(TextView button, int textId, View.OnClickListener action) {
        button.setText(textId);
        button.setOnClickListener(action);
        button.setVisibility(View.VISIBLE);
    }
}
