package com.levichords.app.ui;

import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.domain.Account;
import com.levichords.app.domain.Profile;
import com.levichords.app.platform.BackgroundRunner;

final class AccountScreen implements Navigation.Destination {
    private final SessionActivity activity;
    private final FormField firstName;
    private final FormField currentPassword;
    private final FormField newPassword;
    private final FormField confirmation;
    private final FormErrors nameErrors;
    private final FormErrors passwordErrors;

    AccountScreen(final SessionActivity activity) {
        this.activity = activity;
        firstName = field(R.id.account_first_name);
        currentPassword = field(R.id.account_current_password);
        newPassword = field(R.id.account_new_password);
        confirmation = field(R.id.account_password_confirmation);
        nameErrors = new FormErrors(activity).with("first_name", firstName);
        passwordErrors = new FormErrors(activity).with("old_password", currentPassword)
                .with("new_password1", newPassword).with("new_password2", confirmation);
        bindEvents();
    }

    @Override
    public void onShown() {
        Account account = activity.app().session().profile().account();
        text(R.id.account_username).setText(account.username());
        text(R.id.account_role).setText(RoleNames.of(account.role()));
        text(R.id.account_server).setText(activity.app().session().address().url());
        firstName.setText(account.firstName());
    }

    @Override
    public void onHidden() {
        nameErrors.clear();
        passwordErrors.clear();
        clearPasswords();
    }

    private void bindEvents() {
        text(R.id.account_save_name).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveName();
            }
        });
        text(R.id.account_save_password).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                savePassword();
            }
        });
        text(R.id.account_theme).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.toggleTheme();
            }
        });
        text(R.id.account_logout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmLogout();
            }
        });
    }

    private void saveName() {
        nameErrors.clear();
        final String name = firstName.text();
        activity.remote().read(new BackgroundRunner.Task<Profile>() {
            @Override
            public Profile run() throws Exception {
                return activity.app().api().changeName(name);
            }
        }, new BackgroundRunner.Callback<Profile>() {
            @Override
            public void onSuccess(Profile profile) {
                activity.app().session().saveProfile(profile);
                activity.toast(R.string.name_saved);
            }

            @Override
            public void onFailure(Exception error) {
                nameErrors.show(error);
            }
        });
    }

    private void savePassword() {
        passwordErrors.clear();
        final String current = currentPassword.text();
        final String replacement = newPassword.text();
        final String repeated = confirmation.text();
        activity.remote().read(new BackgroundRunner.Task<Void>() {
            @Override
            public Void run() throws Exception {
                activity.app().api().changePassword(current, replacement, repeated);
                return null;
            }
        }, new BackgroundRunner.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                clearPasswords();
                activity.toast(R.string.password_saved);
            }

            @Override
            public void onFailure(Exception error) {
                passwordErrors.show(error);
            }
        });
    }

    private void confirmLogout() {
        Confirmation.ask(activity, activity.getString(R.string.logout_question), R.string.logout, new Runnable() {
            @Override
            public void run() {
                activity.app().store().signOut();
            }
        });
    }

    private void clearPasswords() {
        currentPassword.setText("");
        newPassword.setText("");
        confirmation.setText("");
    }

    private FormField field(int id) {
        return (FormField) activity.findViewById(id);
    }

    private TextView text(int id) {
        return (TextView) activity.findViewById(id);
    }
}
