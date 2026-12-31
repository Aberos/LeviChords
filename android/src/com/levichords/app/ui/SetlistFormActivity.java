package com.levichords.app.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.domain.Library;
import com.levichords.app.domain.ServiceDate;
import com.levichords.app.domain.Setlist;
import com.levichords.app.domain.SetlistItem;
import com.levichords.app.platform.BackgroundRunner;

import java.util.Calendar;
import java.util.List;

public final class SetlistFormActivity extends SessionActivity implements SetlistItemsEditor.LibrarySource {
    private static final String EXTRA_SETLIST = "setlist";

    private long setlistId;
    private ServiceDate date = ServiceDate.today();
    private TitleBar titleBar;
    private TextView dateButton;
    private FormField description;
    private SetlistItemsEditor items;
    private FormErrors errors;
    private View editor;

    static Intent intent(Context context, long setlistId) {
        return new Intent(context, SetlistFormActivity.class).putExtra(EXTRA_SETLIST, setlistId);
    }

    @Override
    void onReady(Bundle savedInstanceState) {
        setContentView(R.layout.activity_setlist_form);
        setlistId = getIntent().getLongExtra(EXTRA_SETLIST, 0);
        editor = findViewById(R.id.setlist_editor);
        dateButton = (TextView) findViewById(R.id.setlist_date);
        description = (FormField) findViewById(R.id.setlist_description);
        items = new SetlistItemsEditor(this, this, (ViewGroup) findViewById(R.id.setlist_items));
        errors = new FormErrors(this).with("description", description);
        titleBar = new TitleBar(this);
        titleBar.setTitle(getString(setlistId == 0 ? R.string.new_setlist : R.string.edit_setlist), "");
        bindEvents();
        showDate();
        if (setlistId != 0) {
            load();
        }
    }

    @Override
    public Library library() {
        return app().store().library();
    }

    @Override
    public void onLibraryChanged() {
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (items != null) {
            items.render();
        }
    }

    private void bindEvents() {
        titleBar.setPrimary(R.string.action_save, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                save();
            }
        });
        dateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseDate();
            }
        });
        findViewById(R.id.setlist_add_song).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                description.hideKeyboard();
                items.add();
            }
        });
    }

    private void showDate() {
        dateButton.setText(getString(R.string.setlist_title, date.weekday(), date.numeric()));
    }

    private void chooseDate() {
        Calendar current = date.calendar();
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker picker, int year, int month, int day) {
                date = ServiceDate.of(year, month, day);
                showDate();
            }
        }, current.get(Calendar.YEAR), current.get(Calendar.MONTH), current.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void load() {
        editor.setVisibility(View.INVISIBLE);
        titleBar.setBusy(true);
        remote().read(new BackgroundRunner.Task<Setlist>() {
            @Override
            public Setlist run() throws Exception {
                app().store().synchronizeNow();
                return app().api().fetchSetlist(setlistId);
            }
        }, new BackgroundRunner.Callback<Setlist>() {
            @Override
            public void onSuccess(Setlist setlist) {
                date = setlist.date();
                showDate();
                description.setText(setlist.description());
                items.replace(setlist.items());
                editor.setVisibility(View.VISIBLE);
                titleBar.setBusy(false);
            }

            @Override
            public void onFailure(Exception error) {
                toast(ErrorMessages.describe(SetlistFormActivity.this, error));
                finish();
            }
        });
    }

    private void save() {
        errors.clear();
        titleBar.setBusy(true);
        final ServiceDate chosenDate = date;
        final String typedDescription = description.text();
        final List<SetlistItem> chosenItems = items.items();
        remote().write(new BackgroundRunner.Task<Setlist>() {
            @Override
            public Setlist run() throws Exception {
                return setlistId == 0 ? app().api().createSetlist(chosenDate, typedDescription, chosenItems)
                        : app().api().updateSetlist(setlistId, chosenDate, typedDescription, chosenItems);
            }
        }, new BackgroundRunner.Callback<Setlist>() {
            @Override
            public void onSuccess(Setlist setlist) {
                toast(R.string.setlist_saved);
                finish();
            }

            @Override
            public void onFailure(Exception error) {
                titleBar.setBusy(false);
                errors.show(error);
            }
        });
    }
}
