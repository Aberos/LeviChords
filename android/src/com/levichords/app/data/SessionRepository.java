package com.levichords.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.levichords.app.R;
import com.levichords.app.domain.InvalidAddressException;
import com.levichords.app.domain.Profile;
import com.levichords.app.domain.ServerAddress;

import org.json.JSONException;
import org.json.JSONObject;

public final class SessionRepository {
    private static final String PREFERENCES_NAME = "session";
    private static final String KEY_ADDRESS = "address";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_PROFILE = "profile";
    private static final String KEY_SYNCED_AT = "synced_at";

    private final SharedPreferences preferences;
    private final String defaultAddress;

    public SessionRepository(Context context) {
        this.preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        this.defaultAddress = context.getString(R.string.default_address);
    }

    public ServerAddress address() {
        try {
            return ServerAddress.parse(preferences.getString(KEY_ADDRESS, defaultAddress));
        } catch (InvalidAddressException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public void saveAddress(ServerAddress address) {
        preferences.edit().putString(KEY_ADDRESS, address.url()).apply();
    }

    public String token() {
        return preferences.getString(KEY_TOKEN, null);
    }

    public Profile profile() {
        String text = preferences.getString(KEY_PROFILE, null);
        if (text == null) {
            return null;
        }
        try {
            return JsonMapper.profile(new JSONObject(text));
        } catch (JSONException exception) {
            return null;
        }
    }

    public boolean isLoggedIn() {
        return token() != null && profile() != null;
    }

    public void open(LoginResult login) {
        preferences.edit().putString(KEY_TOKEN, login.token()).apply();
        saveProfile(login.profile());
    }

    public void saveProfile(Profile profile) {
        try {
            preferences.edit().putString(KEY_PROFILE, JsonMapper.profileJson(profile).toString()).apply();
        } catch (JSONException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public long syncedAt() {
        return preferences.getLong(KEY_SYNCED_AT, 0);
    }

    public void saveSyncedAt(long time) {
        preferences.edit().putLong(KEY_SYNCED_AT, time).apply();
    }

    public void close() {
        preferences.edit().remove(KEY_TOKEN).remove(KEY_PROFILE).remove(KEY_SYNCED_AT).apply();
    }
}
