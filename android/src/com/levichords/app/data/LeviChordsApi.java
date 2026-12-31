package com.levichords.app.data;

import com.levichords.app.domain.Account;
import com.levichords.app.domain.Profile;
import com.levichords.app.domain.Role;
import com.levichords.app.domain.ServiceDate;
import com.levichords.app.domain.Setlist;
import com.levichords.app.domain.SetlistItem;
import com.levichords.app.domain.Song;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

import javax.net.ssl.SSLSocketFactory;

public final class LeviChordsApi {
    public static final int MAX_SONGS_PER_REQUEST = 100;

    private static final int OK = 200;

    private final SessionRepository session;
    private final JsonHttpClient http;

    public LeviChordsApi(SessionRepository session, SSLSocketFactory secureSockets) {
        this.session = session;
        this.http = new JsonHttpClient(secureSockets);
    }

    public LoginResult login(final String username, final String password, final String device) throws ApiException {
        return call("POST", "/session/", new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return new JSONObject().put("username", username).put("password", password).put("device", device);
            }
        }, new Reader<LoginResult>() {
            @Override
            public LoginResult read(JSONObject json) throws JSONException {
                return new LoginResult(json.getString("token"), JsonMapper.profile(json.getJSONObject("user")));
            }
        });
    }

    public void logout(String token) throws ApiException {
        http.send("DELETE", session.address().apiUrl("/session/current/"), token, null);
    }

    public SyncManifest fetchManifest() throws ApiException {
        return call("GET", "/sync/", null, new Reader<SyncManifest>() {
            @Override
            public SyncManifest read(JSONObject json) throws JSONException {
                return JsonMapper.manifest(json);
            }
        });
    }

    public List<Song> fetchSongs(List<Long> ids) throws ApiException {
        StringBuilder path = new StringBuilder("/songs/?ids=");
        for (int index = 0; index < ids.size(); index++) {
            path.append(index == 0 ? "" : ",").append(ids.get(index));
        }
        return call("GET", path.toString(), null, new Reader<List<Song>>() {
            @Override
            public List<Song> read(JSONObject json) throws JSONException {
                return JsonMapper.songs(json);
            }
        });
    }

    public Song fetchSong(long id) throws ApiException {
        return call("GET", "/songs/" + id + "/", null, new SongReader());
    }

    public Song createSong(String title, String artist, String key, String content) throws ApiException {
        return call("POST", "/songs/", songBody(title, artist, key, content), new SongReader());
    }

    public Song updateSong(long id, String title, String artist, String key, String content) throws ApiException {
        return call("PUT", "/songs/" + id + "/", songBody(title, artist, key, content), new SongReader());
    }

    public void deleteSong(long id) throws ApiException {
        send("DELETE", "/songs/" + id + "/", null);
    }

    public Setlist fetchSetlist(long id) throws ApiException {
        return call("GET", "/setlists/" + id + "/", null, new SetlistReader());
    }

    public Setlist createSetlist(ServiceDate date, String description, List<SetlistItem> items) throws ApiException {
        return call("POST", "/setlists/", setlistBody(date, description, items), new SetlistReader());
    }

    public Setlist updateSetlist(long id, ServiceDate date, String description, List<SetlistItem> items)
            throws ApiException {
        return call("PUT", "/setlists/" + id + "/", setlistBody(date, description, items), new SetlistReader());
    }

    public void deleteSetlist(long id) throws ApiException {
        send("DELETE", "/setlists/" + id + "/", null);
    }

    public List<Account> fetchUsers() throws ApiException {
        return call("GET", "/users/", null, new Reader<List<Account>>() {
            @Override
            public List<Account> read(JSONObject json) throws JSONException {
                return JsonMapper.accounts(json);
            }
        });
    }

    public Account fetchUser(long id) throws ApiException {
        return call("GET", "/users/" + id + "/", null, new Reader<Account>() {
            @Override
            public Account read(JSONObject json) throws JSONException {
                return JsonMapper.account(json);
            }
        });
    }

    public void createUser(final String username, final String firstName, final Role role, final String password,
                           final String confirmation) throws ApiException {
        send("POST", "/users/", new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return new JSONObject().put("username", username).put("first_name", firstName)
                        .put("role", role.apiName()).put("password1", password).put("password2", confirmation);
            }
        });
    }

    public void updateUser(long id, final String username, final String firstName, final Role role,
                           final boolean active, final String newPassword) throws ApiException {
        send("PUT", "/users/" + id + "/", new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return new JSONObject().put("username", username).put("first_name", firstName)
                        .put("role", role.apiName()).put("is_active", active).put("new_password", newPassword);
            }
        });
    }

    public Profile changeName(final String firstName) throws ApiException {
        return call("PUT", "/me/", new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return new JSONObject().put("first_name", firstName);
            }
        }, new Reader<Profile>() {
            @Override
            public Profile read(JSONObject json) throws JSONException {
                return JsonMapper.profile(json);
            }
        });
    }

    public void changePassword(final String current, final String replacement, final String confirmation)
            throws ApiException {
        send("PUT", "/me/password/", new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return new JSONObject().put("old_password", current).put("new_password1", replacement)
                        .put("new_password2", confirmation);
            }
        });
    }

    private void send(String method, String path, Body body) throws ApiException {
        call(method, path, body, new Reader<Void>() {
            @Override
            public Void read(JSONObject json) {
                return null;
            }
        });
    }

    private <T> T call(String method, String path, Body body, Reader<T> reader) throws ApiException {
        try {
            JSONObject content = body == null ? null : body.build();
            return reader.read(http.send(method, session.address().apiUrl(path), session.token(), content));
        } catch (JSONException exception) {
            throw ApiException.invalidResponse(OK, exception);
        } catch (IllegalArgumentException exception) {
            throw ApiException.invalidResponse(OK, exception);
        }
    }

    private static Body songBody(final String title, final String artist, final String key, final String content) {
        return new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return JsonMapper.songBody(title, artist, key, content);
            }
        };
    }

    private static Body setlistBody(final ServiceDate date, final String description, final List<SetlistItem> items) {
        return new Body() {
            @Override
            public JSONObject build() throws JSONException {
                return JsonMapper.setlistBody(date, description, items);
            }
        };
    }

    private interface Body {
        JSONObject build() throws JSONException;
    }

    private interface Reader<T> {
        T read(JSONObject json) throws JSONException;
    }

    private static final class SongReader implements Reader<Song> {
        @Override
        public Song read(JSONObject json) throws JSONException {
            return JsonMapper.song(json);
        }
    }

    private static final class SetlistReader implements Reader<Setlist> {
        @Override
        public Setlist read(JSONObject json) throws JSONException {
            return JsonMapper.setlist(json);
        }
    }
}
