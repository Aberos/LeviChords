package com.levichords.app.domain;

public enum Role {
    ADMIN("admin"),
    EDITOR("editor"),
    READER("reader");

    private final String apiName;

    Role(String apiName) {
        this.apiName = apiName;
    }

    public String apiName() {
        return apiName;
    }

    public static Role fromApiName(String name) {
        for (Role role : values()) {
            if (role.apiName.equals(name)) {
                return role;
            }
        }
        return null;
    }
}
