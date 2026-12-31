package com.levichords.app.ui;

import com.levichords.app.R;
import com.levichords.app.domain.Role;

final class RoleNames {
    private RoleNames() {
    }

    static int of(Role role) {
        if (role == null) {
            return R.string.role_none;
        }
        switch (role) {
            case ADMIN:
                return R.string.role_admin;
            case EDITOR:
                return R.string.role_editor;
            default:
                return R.string.role_reader;
        }
    }
}
