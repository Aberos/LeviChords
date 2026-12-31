package com.levichords.app.ui;

import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import com.levichords.app.R;

final class ListPanel {
    private final TextView title;
    private final TextView count;
    private final TextView addButton;
    private final TextView message;
    private final EditText search;
    private final ListView rows;

    ListPanel(View root) {
        title = (TextView) root.findViewById(R.id.list_title);
        count = (TextView) root.findViewById(R.id.list_count);
        addButton = (TextView) root.findViewById(R.id.list_add);
        message = (TextView) root.findViewById(R.id.list_message);
        search = (EditText) root.findViewById(R.id.list_search);
        rows = (ListView) root.findViewById(R.id.list_rows);
    }

    void setTitle(int textId) {
        title.setText(textId);
    }

    void setCount(String text) {
        count.setText(text);
    }

    void setAdd(int textId, View.OnClickListener action) {
        addButton.setText(textId);
        addButton.setOnClickListener(action);
    }

    void allowAdding(boolean allowed) {
        addButton.setVisibility(allowed ? View.VISIBLE : View.GONE);
    }

    void showMessage(String text) {
        message.setText(text);
    }

    EditText search() {
        return search;
    }

    ListView rows() {
        return rows;
    }
}
