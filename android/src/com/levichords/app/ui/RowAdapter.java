package com.levichords.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import com.levichords.app.R;

import java.util.ArrayList;
import java.util.List;

abstract class RowAdapter<T> extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<T> items = new ArrayList<T>();

    RowAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    abstract void bind(RowViews row, T item, int position);

    final void replace(List<? extends T> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public final int getCount() {
        return items.size();
    }

    @Override
    public final T getItem(int position) {
        return items.get(position);
    }

    @Override
    public final long getItemId(int position) {
        return position;
    }

    @Override
    public final View getView(int position, View convertView, ViewGroup parent) {
        View root = convertView;
        if (root == null) {
            root = inflater.inflate(R.layout.row_item, parent, false);
            root.setTag(new RowViews(root));
        }
        bind((RowViews) root.getTag(), getItem(position), position);
        return root;
    }
}
