package com.levichords.app.domain;

import java.util.Collections;
import java.util.Set;

public final class Profile {
    private final Account account;
    private final Set<String> permissions;

    public Profile(Account account, Set<String> permissions) {
        this.account = account;
        this.permissions = Collections.unmodifiableSet(permissions);
    }

    public Account account() {
        return account;
    }

    public boolean can(Permission permission) {
        return permissions.contains(permission.apiName());
    }
}
