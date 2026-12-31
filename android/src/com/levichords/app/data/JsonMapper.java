package com.levichords.app.data;

import com.levichords.app.domain.Account;
import com.levichords.app.domain.Permission;
import com.levichords.app.domain.Profile;
import com.levichords.app.domain.Role;
import com.levichords.app.domain.ServiceDate;
import com.levichords.app.domain.Setlist;
import com.levichords.app.domain.SetlistItem;
import com.levichords.app.domain.Song;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class JsonMapper {
    private JsonMapper() {
    }

    static Song song(JSONObject json) throws JSONException {
        return new Song(json.getLong("id"), json.getString("version"), json.getString("title"),
                json.getString("artist"), json.getString("key"), json.getString("content"));
    }

    static List<Song> songs(JSONObject json) throws JSONException {
        JSONArray array = json.getJSONArray("songs");
        List<Song> songs = new ArrayList<Song>();
        for (int index = 0; index < array.length(); index++) {
            songs.add(song(array.getJSONObject(index)));
        }
        return songs;
    }

    static JSONObject songBody(String title, String artist, String key, String content) throws JSONException {
        return new JSONObject().put("title", title).put("artist", artist).put("key", key).put("content", content);
    }

    static Setlist setlist(JSONObject json) throws JSONException {
        JSONArray array = json.getJSONArray("items");
        List<SetlistItem> items = new ArrayList<SetlistItem>();
        for (int index = 0; index < array.length(); index++) {
            JSONObject item = array.getJSONObject(index);
            items.add(new SetlistItem(item.getLong("song"), item.getInt("semitones")));
        }
        return new Setlist(json.getLong("id"), ServiceDate.parse(json.getString("date")),
                json.getString("description"), items);
    }

    static JSONObject setlistBody(ServiceDate date, String description, List<SetlistItem> items)
            throws JSONException {
        JSONArray array = new JSONArray();
        for (SetlistItem item : items) {
            array.put(new JSONObject().put("song", item.songId()).put("semitones", item.semitones()));
        }
        return new JSONObject().put("date", date.iso()).put("description", description).put("items", array);
    }

    static SyncManifest manifest(JSONObject json) throws JSONException {
        JSONArray setlistArray = json.getJSONArray("setlists");
        List<Setlist> setlists = new ArrayList<Setlist>();
        for (int index = 0; index < setlistArray.length(); index++) {
            setlists.add(setlist(setlistArray.getJSONObject(index)));
        }
        JSONArray songArray = json.getJSONArray("songs");
        Map<Long, String> versions = new HashMap<Long, String>();
        for (int index = 0; index < songArray.length(); index++) {
            JSONObject song = songArray.getJSONObject(index);
            versions.put(song.getLong("id"), song.getString("version"));
        }
        return new SyncManifest(profile(json.getJSONObject("user")), setlists, versions);
    }

    static Account account(JSONObject json) throws JSONException {
        return new Account(json.getLong("id"), json.getString("username"), json.getString("first_name"),
                Role.fromApiName(json.getString("role")), json.getBoolean("is_active"),
                json.getBoolean("is_superuser"), json.getBoolean("can_edit"));
    }

    static List<Account> accounts(JSONObject json) throws JSONException {
        JSONArray array = json.getJSONArray("users");
        List<Account> accounts = new ArrayList<Account>();
        for (int index = 0; index < array.length(); index++) {
            accounts.add(account(array.getJSONObject(index)));
        }
        return accounts;
    }

    static Profile profile(JSONObject json) throws JSONException {
        JSONArray array = json.getJSONArray("permissions");
        Set<String> permissions = new HashSet<String>();
        for (int index = 0; index < array.length(); index++) {
            permissions.add(array.getString(index));
        }
        return new Profile(account(json), permissions);
    }

    static JSONObject profileJson(Profile profile) throws JSONException {
        Account account = profile.account();
        JSONArray permissions = new JSONArray();
        for (Permission permission : Permission.values()) {
            if (profile.can(permission)) {
                permissions.put(permission.apiName());
            }
        }
        return new JSONObject().put("id", account.id()).put("username", account.username())
                .put("first_name", account.firstName())
                .put("role", account.role() == null ? "" : account.role().apiName())
                .put("is_active", account.isActive()).put("is_superuser", account.isSuperuser())
                .put("can_edit", account.isEditable()).put("permissions", permissions);
    }
}
