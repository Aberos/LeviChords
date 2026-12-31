package com.levichords.app.data;

import com.levichords.app.domain.Profile;
import com.levichords.app.domain.Setlist;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class SyncManifest {
    private final Profile profile;
    private final List<Setlist> setlists;
    private final Map<Long, String> songVersions;

    SyncManifest(Profile profile, List<Setlist> setlists, Map<Long, String> songVersions) {
        this.profile = profile;
        this.setlists = Collections.unmodifiableList(setlists);
        this.songVersions = Collections.unmodifiableMap(songVersions);
    }

    public Profile profile() {
        return profile;
    }

    public List<Setlist> setlists() {
        return setlists;
    }

    public Map<Long, String> songVersions() {
        return songVersions;
    }
}
