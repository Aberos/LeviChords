package com.levichords.app.data;

import com.levichords.app.domain.Profile;

public final class LoginResult {
    private final String token;
    private final Profile profile;

    LoginResult(String token, Profile profile) {
        this.token = token;
        this.profile = profile;
    }

    public String token() {
        return token;
    }

    public Profile profile() {
        return profile;
    }
}
