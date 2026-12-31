package com.levichords.app.domain;

public final class Account {
    private final long id;
    private final String username;
    private final String firstName;
    private final Role role;
    private final boolean active;
    private final boolean superuser;
    private final boolean editable;

    public Account(long id, String username, String firstName, Role role, boolean active, boolean superuser,
                   boolean editable) {
        this.id = id;
        this.username = username;
        this.firstName = firstName;
        this.role = role;
        this.active = active;
        this.superuser = superuser;
        this.editable = editable;
    }

    public long id() {
        return id;
    }

    public String username() {
        return username;
    }

    public String firstName() {
        return firstName;
    }

    public String displayName() {
        return firstName.isEmpty() ? username : firstName;
    }

    public Role role() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isSuperuser() {
        return superuser;
    }

    public boolean isEditable() {
        return editable;
    }
}
