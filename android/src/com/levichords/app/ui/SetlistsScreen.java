package com.levichords.app.ui;

import android.content.Intent;
import android.view.View;
import android.widget.AdapterView;

import com.levichords.app.R;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.Setlist;

import java.util.List;

final class SetlistsScreen implements Navigation.Destination {
    private final SessionActivity activity;
    private final ListPanel panel;
    private final RowAdapter<Setlist> adapter;

    SetlistsScreen(final SessionActivity activity) {
        this.activity = activity;
        this.panel = new ListPanel(activity.findViewById(R.id.screen_setlists));
        this.adapter = new RowAdapter<Setlist>(activity) {
            @Override
            void bind(RowViews row, Setlist setlist, int position) {
                int count = setlist.items().size();
                row.showTile(setlist.date().day(), setlist.date().monthAndYear());
                row.show(setlist.date().weekday(), setlist.description(),
                        activity.getResources().getQuantityString(R.plurals.song_count, count, count));
            }
        };
        panel.setTitle(R.string.nav_setlists);
        panel.rows().setAdapter(adapter);
        panel.rows().setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                activity.startActivity(SetlistActivity.intent(activity, adapter.getItem(position).id()));
            }
        });
        panel.setAdd(R.string.new_setlist, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.startActivity(new Intent(activity, SetlistFormActivity.class));
            }
        });
    }

    void refresh() {
        List<Setlist> setlists = activity.library().setlists();
        int count = setlists.size();
        adapter.replace(setlists);
        panel.setCount(activity.getResources().getQuantityString(R.plurals.setlist_count, count, count));
        panel.showMessage(count == 0 ? activity.getString(R.string.no_setlists) : "");
        panel.allowAdding(activity.can(Permission.ADD_SETLIST));
    }

    @Override
    public void onShown() {
        refresh();
    }

    @Override
    public void onHidden() {
    }
}
