package com.levichords.app.ui;

import android.content.Context;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.levichords.app.R;
import com.levichords.app.platform.Keyboard;

public final class FormField extends LinearLayout {
    private static final String ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android";

    private final TextView label;
    private final EditText input;
    private final TextView error;

    public FormField(Context context, AttributeSet attributes) {
        super(context, attributes);
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.form_field, this, true);
        label = (TextView) findViewById(R.id.field_label);
        input = (EditText) findViewById(R.id.field_input);
        error = (TextView) findViewById(R.id.field_error);
        setLabel(attributes.getAttributeResourceValue(ANDROID_NAMESPACE, "label", R.string.app_name));
        input.setInputType(attributes.getAttributeIntValue(ANDROID_NAMESPACE, "inputType", InputType.TYPE_CLASS_TEXT)
                | InputType.TYPE_CLASS_TEXT);
        input.setSaveEnabled(false);
    }

    void setLabel(int textId) {
        label.setText(textId);
    }

    String text() {
        return input.getText().toString();
    }

    void setText(String text) {
        input.setText(text);
        input.setSelection(input.length());
    }

    void showError(String message) {
        error.setText(message);
        error.setVisibility(message == null ? GONE : VISIBLE);
    }

    void submitFromKeyboard(final Runnable submission) {
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView view, int action, KeyEvent event) {
                if (action == EditorInfo.IME_ACTION_DONE) {
                    submission.run();
                    return true;
                }
                return false;
            }
        });
    }

    void hideKeyboard() {
        Keyboard.hide(input);
    }
}
