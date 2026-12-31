package com.levichords.app.ui;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.levichords.app.R;

import java.util.ArrayList;
import java.util.List;

final class Navigation {
    interface Destination {
        void onShown();

        void onHidden();
    }

    private static final int ICON_CHILD = 0;
    private static final int LABEL_CHILD = 1;

    private final Activity activity;
    private final int selectedColor;
    private final int idleColor;
    private final List<Screen> screens = new ArrayList<Screen>();
    private Screen current;

    Navigation(Activity activity) {
        this.activity = activity;
        this.selectedColor = activity.getResources().getColor(R.color.accent_text);
        this.idleColor = activity.getResources().getColor(R.color.muted);
    }

    void addScreen(int itemId, int contentId, Icon icon, Destination destination) {
        ViewGroup item = (ViewGroup) activity.findViewById(itemId);
        ((IconView) item.getChildAt(ICON_CHILD)).setIcon(icon);
        final Screen screen = new Screen(item, activity.findViewById(contentId), destination);
        paint(item, idleColor);
        screens.add(screen);
        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                select(screen);
            }
        });
    }

    void selectAt(int position) {
        select(screens.get(position));
    }

    int position() {
        return screens.indexOf(current);
    }

    private void select(Screen target) {
        if (target == current) {
            return;
        }
        if (current != null) {
            current.destination.onHidden();
        }
        current = target;
        for (Screen screen : screens) {
            boolean selected = screen == target;
            screen.content.setVisibility(selected ? View.VISIBLE : View.GONE);
            paint(screen.item, selected ? selectedColor : idleColor);
        }
        target.destination.onShown();
    }

    private static void paint(ViewGroup item, int color) {
        ((IconView) item.getChildAt(ICON_CHILD)).setIconColor(color);
        ((TextView) item.getChildAt(LABEL_CHILD)).setTextColor(color);
    }

    private static final class Screen {
        private final ViewGroup item;
        private final View content;
        private final Destination destination;

        Screen(ViewGroup item, View content, Destination destination) {
            this.item = item;
            this.content = content;
            this.destination = destination;
        }
    }
}
