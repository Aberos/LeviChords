package com.levichords.app.ui;

import android.content.Context;

import com.levichords.app.R;
import com.levichords.app.data.ApiException;

final class ErrorMessages {
    private ErrorMessages() {
    }

    static String describe(Context context, Exception error) {
        if (!(error instanceof ApiException)) {
            return context.getString(R.string.error_unexpected);
        }
        ApiException apiError = (ApiException) error;
        switch (apiError.reason()) {
            case UNREACHABLE:
                return context.getString(R.string.error_unreachable);
            case INVALID_RESPONSE:
                return context.getString(R.string.error_invalid_response, apiError.statusCode());
            default:
                return apiError.serverMessage();
        }
    }
}
