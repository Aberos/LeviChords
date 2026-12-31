package com.levichords.app.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.data.LoginResult;
import com.levichords.app.domain.InvalidAddressException;
import com.levichords.app.domain.ServerAddress;
import com.levichords.app.platform.BackgroundRunner;

public final class LoginActivity extends BaseActivity {
    private FormField username;
    private FormField password;
    private FormField server;
    private TextView submit;
    private FormErrors errors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        username = (FormField) findViewById(R.id.login_username);
        password = (FormField) findViewById(R.id.login_password);
        server = (FormField) findViewById(R.id.login_server);
        submit = (TextView) findViewById(R.id.login_submit);
        errors = new FormErrors(this).with("username", username).with("password", password);
        server.setText(app().session().address().url());
        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                login();
            }
        });
        Runnable submission = new Runnable() {
            @Override
            public void run() {
                login();
            }
        };
        password.submitFromKeyboard(submission);
        server.submitFromKeyboard(submission);
        findViewById(R.id.login_change_server).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                server.setVisibility(View.VISIBLE);
                view.setVisibility(View.GONE);
            }
        });
    }

    private void login() {
        errors.clear();
        server.hideKeyboard();
        if (!saveAddress()) {
            return;
        }
        setBusy(true);
        final String typedUsername = username.text().trim();
        final String typedPassword = password.text();
        app().runner().run(new BackgroundRunner.Task<LoginResult>() {
            @Override
            public LoginResult run() throws Exception {
                return app().api().login(typedUsername, typedPassword, Build.MODEL);
            }
        }, new BackgroundRunner.Callback<LoginResult>() {
            @Override
            public void onSuccess(LoginResult login) {
                app().store().signIn(login);
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }

            @Override
            public void onFailure(Exception error) {
                setBusy(false);
                errors.show(error);
            }
        });
    }

    private boolean saveAddress() {
        try {
            app().session().saveAddress(ServerAddress.parse(server.text()));
            server.showError(null);
            return true;
        } catch (InvalidAddressException exception) {
            boolean insecure = exception.reason() == InvalidAddressException.Reason.INSECURE;
            server.setVisibility(View.VISIBLE);
            server.showError(getString(insecure ? R.string.address_insecure : R.string.address_invalid));
            return false;
        }
    }

    private void setBusy(boolean busy) {
        submit.setEnabled(!busy);
        submit.setText(busy ? R.string.login_running : R.string.action_login);
    }
}
