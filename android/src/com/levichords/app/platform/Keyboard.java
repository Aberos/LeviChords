package com.levichords.app.platform;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

public final class Keyboard {
    private Keyboard() {
    }

    public static void show(View field) {
        field.requestFocus();
        manager(field).showSoftInput(field, InputMethodManager.SHOW_IMPLICIT);
    }

    public static void hide(View field) {
        manager(field).hideSoftInputFromWindow(field.getWindowToken(), 0);
        field.clearFocus();
    }

    private static InputMethodManager manager(View view) {
        return (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
    }
}
