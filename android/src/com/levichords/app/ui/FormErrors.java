package com.levichords.app.ui;

import com.levichords.app.data.ApiException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

final class FormErrors {
    private final BaseActivity activity;
    private final Map<String, FormField> fields = new LinkedHashMap<String, FormField>();

    FormErrors(BaseActivity activity) {
        this.activity = activity;
    }

    FormErrors with(String apiName, FormField field) {
        fields.put(apiName, field);
        return this;
    }

    void clear() {
        for (FormField field : fields.values()) {
            field.showError(null);
            field.hideKeyboard();
        }
    }

    void show(Exception error) {
        Map<String, String> messages = error instanceof ApiException ? ((ApiException) error).fieldErrors()
                : Collections.<String, String>emptyMap();
        StringBuilder text = new StringBuilder(ErrorMessages.describe(activity, error));
        for (Map.Entry<String, String> message : messages.entrySet()) {
            FormField field = fields.get(message.getKey());
            if (field != null) {
                field.showError(message.getValue());
            } else if (text.indexOf(message.getValue()) < 0) {
                text.append('\n').append(message.getValue());
            }
        }
        activity.toast(text.toString());
    }
}
