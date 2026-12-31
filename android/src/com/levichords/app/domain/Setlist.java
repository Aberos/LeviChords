package com.levichords.app.domain;

import java.util.Collections;
import java.util.List;

public final class Setlist {
    private final long id;
    private final ServiceDate date;
    private final String description;
    private final List<SetlistItem> items;

    public Setlist(long id, ServiceDate date, String description, List<SetlistItem> items) {
        this.id = id;
        this.date = date;
        this.description = description;
        this.items = Collections.unmodifiableList(items);
    }

    public long id() {
        return id;
    }

    public ServiceDate date() {
        return date;
    }

    public String description() {
        return description;
    }

    public List<SetlistItem> items() {
        return items;
    }
}
