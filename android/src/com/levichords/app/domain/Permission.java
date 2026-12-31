package com.levichords.app.domain;

public enum Permission {
    ADD_SONG("songs.add_song"),
    CHANGE_SONG("songs.change_song"),
    DELETE_SONG("songs.delete_song"),
    ADD_SETLIST("setlists.add_setlist"),
    CHANGE_SETLIST("setlists.change_setlist"),
    DELETE_SETLIST("setlists.delete_setlist"),
    VIEW_USERS("auth.view_user"),
    ADD_USER("auth.add_user");

    private final String apiName;

    Permission(String apiName) {
        this.apiName = apiName;
    }

    public String apiName() {
        return apiName;
    }
}
