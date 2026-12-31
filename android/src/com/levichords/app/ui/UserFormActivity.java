package com.levichords.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;

import com.levichords.app.R;
import com.levichords.app.domain.Account;
import com.levichords.app.domain.Role;
import com.levichords.app.platform.BackgroundRunner;

import java.util.EnumMap;
import java.util.Map;

public final class UserFormActivity extends SessionActivity {
    private static final String EXTRA_USER = "user";

    private final Map<Role, View> roleButtons = new EnumMap<Role, View>(Role.class);
    private long userId;
    private Role role = Role.READER;
    private TitleBar titleBar;
    private FormField username;
    private FormField firstName;
    private FormField password;
    private FormField confirmation;
    private CheckBox active;
    private View editor;
    private FormErrors errors;

    static Intent intent(Context context, long userId) {
        return new Intent(context, UserFormActivity.class).putExtra(EXTRA_USER, userId);
    }

    @Override
    void onReady(Bundle savedInstanceState) {
        setContentView(R.layout.activity_user_form);
        userId = getIntent().getLongExtra(EXTRA_USER, 0);
        username = (FormField) findViewById(R.id.user_username);
        firstName = (FormField) findViewById(R.id.user_first_name);
        password = (FormField) findViewById(R.id.user_password);
        confirmation = (FormField) findViewById(R.id.user_password_confirmation);
        active = (CheckBox) findViewById(R.id.user_active);
        editor = findViewById(R.id.user_editor);
        errors = new FormErrors(this).with("username", username).with("first_name", firstName)
                .with(isNew() ? "password1" : "new_password", password).with("password2", confirmation);
        titleBar = new TitleBar(this);
        titleBar.setTitle(getString(isNew() ? R.string.new_user : R.string.edit_user), "");
        titleBar.setPrimary(R.string.action_save, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                save();
            }
        });
        bindRole(Role.READER, R.id.role_reader);
        bindRole(Role.EDITOR, R.id.role_editor);
        bindRole(Role.ADMIN, R.id.role_admin);
        selectRole(role);
        active.setChecked(true);
        active.setVisibility(isNew() ? View.GONE : View.VISIBLE);
        if (!isNew()) {
            password.setLabel(R.string.field_new_password_optional);
            confirmation.setVisibility(View.INVISIBLE);
            load();
        }
    }

    @Override
    public void onLibraryChanged() {
    }

    private boolean isNew() {
        return userId == 0;
    }

    private void bindRole(final Role choice, int viewId) {
        View button = findViewById(viewId);
        roleButtons.put(choice, button);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectRole(choice);
            }
        });
    }

    private void selectRole(Role choice) {
        role = choice;
        for (Map.Entry<Role, View> entry : roleButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == choice);
        }
    }

    private void show(Account account) {
        boolean ownAccount = account.id() == app().session().profile().account().id();
        username.setText(account.username());
        firstName.setText(account.firstName());
        selectRole(account.role() == null ? Role.READER : account.role());
        for (View button : roleButtons.values()) {
            button.setEnabled(!ownAccount && !account.isSuperuser());
        }
        active.setChecked(account.isActive());
        active.setEnabled(!ownAccount);
    }

    private void load() {
        editor.setVisibility(View.INVISIBLE);
        titleBar.setBusy(true);
        remote().read(new BackgroundRunner.Task<Account>() {
            @Override
            public Account run() throws Exception {
                return app().api().fetchUser(userId);
            }
        }, new BackgroundRunner.Callback<Account>() {
            @Override
            public void onSuccess(Account account) {
                show(account);
                editor.setVisibility(View.VISIBLE);
                titleBar.setBusy(false);
            }

            @Override
            public void onFailure(Exception error) {
                toast(ErrorMessages.describe(UserFormActivity.this, error));
                finish();
            }
        });
    }

    private void save() {
        errors.clear();
        titleBar.setBusy(true);
        final String typedUsername = username.text();
        final String typedName = firstName.text();
        final String typedPassword = password.text();
        final String typedConfirmation = confirmation.text();
        final Role chosenRole = role;
        final boolean chosenActive = active.isChecked();
        remote().write(new BackgroundRunner.Task<Void>() {
            @Override
            public Void run() throws Exception {
                if (isNew()) {
                    app().api().createUser(typedUsername, typedName, chosenRole, typedPassword, typedConfirmation);
                } else {
                    app().api().updateUser(userId, typedUsername, typedName, chosenRole, chosenActive,
                            typedPassword);
                }
                return null;
            }
        }, new BackgroundRunner.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                toast(R.string.user_saved);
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
