package com.levichords.app.ui;

import android.content.Intent;
import android.view.View;
import android.widget.AdapterView;

import com.levichords.app.R;
import com.levichords.app.domain.Account;
import com.levichords.app.domain.Permission;
import com.levichords.app.platform.BackgroundRunner;

import java.util.Collections;
import java.util.List;

final class UsersScreen implements Navigation.Destination {
    private final SessionActivity activity;
    private final ListPanel panel;
    private final RowAdapter<Account> adapter;

    UsersScreen(final SessionActivity activity) {
        this.activity = activity;
        this.panel = new ListPanel(activity.findViewById(R.id.screen_users));
        this.adapter = new RowAdapter<Account>(activity) {
            @Override
            void bind(RowViews row, Account account, int position) {
                row.hideTile();
                row.show(account.displayName(), describe(account), activity.getString(RoleNames.of(account.role())));
            }
        };
        panel.setTitle(R.string.nav_users);
        panel.rows().setAdapter(adapter);
        panel.rows().setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Account account = adapter.getItem(position);
                if (account.isEditable()) {
                    activity.startActivity(UserFormActivity.intent(activity, account.id()));
                }
            }
        });
        panel.setAdd(R.string.new_user, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.startActivity(new Intent(activity, UserFormActivity.class));
            }
        });
    }

    void load() {
        panel.allowAdding(activity.can(Permission.ADD_USER));
        if (adapter.getCount() == 0) {
            panel.showMessage(activity.getString(R.string.loading));
        }
        activity.remote().read(new BackgroundRunner.Task<List<Account>>() {
            @Override
            public List<Account> run() throws Exception {
                return activity.app().api().fetchUsers();
            }
        }, new BackgroundRunner.Callback<List<Account>>() {
            @Override
            public void onSuccess(List<Account> accounts) {
                int count = accounts.size();
                adapter.replace(accounts);
                panel.setCount(activity.getResources().getQuantityString(R.plurals.user_count, count, count));
                panel.showMessage("");
            }

            @Override
            public void onFailure(Exception error) {
                adapter.replace(Collections.<Account>emptyList());
                panel.setCount("");
                panel.showMessage(ErrorMessages.describe(activity, error));
            }
        });
    }

    @Override
    public void onShown() {
        load();
    }

    @Override
    public void onHidden() {
    }

    private String describe(Account account) {
        String text = account.username();
        if (account.id() == activity.app().session().profile().account().id()) {
            text = activity.getString(R.string.user_you, text);
        }
        return account.isActive() ? text : activity.getString(R.string.user_inactive, text);
    }
}
