"""Tests for the JSON API used by the Android app."""

import json
from collections.abc import Iterator
from datetime import timedelta
from typing import Any

import pytest
from django.contrib.auth.models import User
from django.core.cache import cache
from django.test import Client
from django.urls import reverse
from django.utils import timezone

from apps.api.models import DeviceToken
from apps.api.services import IDLE_LIMIT, MAX_LOGIN_FAILURES, TokenService
from apps.setlists.models import Setlist
from apps.songs.models import Song
from apps.users.roles import Role
from apps.users.services import UserService
from conftest import create_user

pytestmark = pytest.mark.django_db

PASSWORD = "senha-123"


class Device:
    """Small client that sends the token and JSON like the app does."""

    def __init__(self, user: User) -> None:
        """Connect a device for the user."""
        self.client = Client(enforce_csrf_checks=True)
        self.token = TokenService.issue(user, "Tablet")

    def call(
        self, method: str, name: str, *args: Any, body: Any = None
    ) -> Any:
        """Call a route of the API and return the response."""
        return self.client.generic(
            method,
            reverse(f"api:{name}", args=args),
            data="" if body is None else json.dumps(body),
            content_type="application/json",
            headers={"Authorization": f"Bearer {self.token}"},
        )


@pytest.fixture(autouse=True)
def clean_cache() -> Iterator[None]:
    """Forget the login failures between tests."""
    cache.clear()
    yield
    cache.clear()


@pytest.fixture
def device(user: User) -> Device:
    """Return the device of an editor."""
    return Device(user)


@pytest.fixture
def reader_device(db: None) -> Device:
    """Return the device of a reader."""
    return Device(create_user("leitor", Role.READER))


@pytest.fixture
def manager_device(manager: User) -> Device:
    """Return the device of an administrator."""
    return Device(manager)


def _login(client: Client, password: str, username: str = "musico") -> Any:
    """Send a login request."""
    return client.post(
        reverse("api:session"),
        {"username": username, "password": password, "device": "Tablet"},
        content_type="application/json",
    )


def test_login_returns_a_working_token(client: Client, user: User) -> None:
    """The token is accepted and is not stored as it is."""
    data = _login(client, PASSWORD).json()
    response = client.get(
        reverse("api:sync"),
        headers={"Authorization": f"Bearer {data['token']}"},
    )
    assert response.status_code == 200
    assert data["user"]["role"] == "editor"
    assert "songs.change_song" in data["user"]["permissions"]
    assert "auth.view_user" not in data["user"]["permissions"]
    assert DeviceToken.objects.get().digest != data["token"]


def test_login_rejects_a_wrong_password(client: Client, user: User) -> None:
    """A wrong password returns a message and no token."""
    response = _login(client, "errada")
    assert response.status_code == 400
    assert response.json()["error"]
    assert not DeviceToken.objects.exists()


def test_login_is_blocked_after_many_failures(
    client: Client, user: User
) -> None:
    """Even the right password waits after too many failures."""
    for _ in range(MAX_LOGIN_FAILURES):
        _login(client, "errada")
    assert _login(client, PASSWORD).status_code == 429


def test_requires_a_token(logged_client: Client) -> None:
    """The session of the site does not open the API."""
    response = logged_client.get(reverse("api:sync"))
    assert response.status_code == 401
    assert response.json()["error"]


def test_logout_disconnects_only_this_device(
    device: Device, user: User
) -> None:
    """The other devices of the user stay connected."""
    other = Device(user)
    assert device.call("DELETE", "current-session").status_code == 204
    assert device.call("GET", "sync").status_code == 401
    assert other.call("GET", "sync").status_code == 200


def test_deactivated_user_loses_access(device: Device, user: User) -> None:
    """Deactivating the account disconnects its devices."""
    user.is_active = False
    user.save()
    assert device.call("GET", "sync").status_code == 401


def test_password_change_elsewhere_disconnects(
    device: Device, user: User
) -> None:
    """A password changed on the site disconnects the devices."""
    user.set_password("Violao-2026!")
    user.save()
    assert device.call("GET", "sync").status_code == 401


def test_idle_device_is_disconnected(device: Device) -> None:
    """A device unused for a long time needs a new login."""
    unused_since = timezone.now() - IDLE_LIMIT - timedelta(days=1)
    DeviceToken.objects.update(last_used_at=unused_since)
    assert device.call("GET", "sync").status_code == 401


def test_own_password_change_keeps_this_device(
    device: Device, user: User
) -> None:
    """Only the device that changed the password stays connected."""
    other = Device(user)
    body = {
        "old_password": PASSWORD,
        "new_password1": "Violao-2026!",
        "new_password2": "Violao-2026!",
    }
    assert device.call("PUT", "password", body=body).status_code == 204
    assert device.call("GET", "sync").status_code == 200
    assert other.call("GET", "sync").status_code == 401


def test_password_errors_name_the_field(device: Device) -> None:
    """The wrong current password is reported on its field."""
    body = {
        "old_password": "errada",
        "new_password1": "Violao-2026!",
        "new_password2": "Violao-2026!",
    }
    response = device.call("PUT", "password", body=body)
    assert response.status_code == 400
    assert "old_password" in response.json()["fields"]


def test_changes_the_own_name(device: Device, user: User) -> None:
    """The profile changes only the name."""
    body = {"first_name": "Davi", "is_superuser": True}
    assert device.call("PUT", "profile", body=body).status_code == 200
    user.refresh_from_db()
    assert user.first_name == "Davi"
    assert not user.is_superuser


def test_sync_lists_setlists_and_song_versions(
    reader_device: Device, song: Song
) -> None:
    """The version of a song changes when the song is saved."""
    setlist = Setlist.objects.create(date="2026-11-01", description="Manhã")
    setlist.items.create(song=song, position=1, semitones=2)
    before = reader_device.call("GET", "sync").json()
    song.save()
    after = reader_device.call("GET", "sync").json()
    assert before["setlists"] == [
        {
            "id": setlist.pk,
            "date": "2026-11-01",
            "description": "Manhã",
            "items": [{"song": song.pk, "semitones": 2}],
        }
    ]
    assert before["songs"][0]["id"] == song.pk
    assert before["songs"][0]["version"] != after["songs"][0]["version"]


def test_sync_uses_a_fixed_number_of_queries(
    device: Device, song: Song, django_assert_max_num_queries: Any
) -> None:
    """More setlists do not mean more queries."""
    for day in range(1, 9):
        setlist = Setlist.objects.create(date=f"2026-11-0{day}")
        setlist.items.create(song=song, position=1)
    with django_assert_max_num_queries(8):
        device.call("GET", "sync")


def test_user_without_level_cannot_sync() -> None:
    """A user without an access level sees nothing."""
    outsider = Device(User.objects.create_user("visitante"))
    assert outsider.call("GET", "sync").status_code == 403


def test_downloads_songs_in_a_batch(reader_device: Device, song: Song) -> None:
    """Existing songs are returned and missing ones are ignored."""
    url = f"{reverse('api:songs')}?ids={song.pk},99999"
    response = reader_device.client.get(
        url, headers={"Authorization": f"Bearer {reader_device.token}"}
    )
    (data,) = response.json()["songs"]
    assert data["content"] == song.content
    assert data["key"] == "G"


@pytest.mark.parametrize("ids", ["1,x", ",".join(["1"] * 101)])
def test_rejects_invalid_batches(reader_device: Device, ids: str) -> None:
    """Invalid or very large batches are refused."""
    response = reader_device.client.get(
        f"{reverse('api:songs')}?ids={ids}",
        headers={"Authorization": f"Bearer {reader_device.token}"},
    )
    assert response.status_code == 400


def test_editor_creates_changes_and_deletes_a_song(device: Device) -> None:
    """An editor manages songs with the rules of the site."""
    body = {"title": "Aclame", "artist": "", "key": "D", "content": "\u200bD"}
    created = device.call("POST", "songs", body=body)
    pk = created.json()["id"]
    assert created.status_code == 201
    assert created.json()["content"] == "D"
    body["title"] = "Aclame ao Senhor"
    assert device.call("PUT", "song", pk, body=body).status_code == 200
    shown = device.call("GET", "song", pk).json()
    assert shown["title"] == "Aclame ao Senhor"
    assert device.call("DELETE", "song", pk).status_code == 204
    assert device.call("GET", "song", pk).status_code == 404


def test_song_errors_name_the_field(device: Device) -> None:
    """Invalid fields are listed by name."""
    body = {"title": "", "key": "H", "content": "G"}
    response = device.call("POST", "songs", body=body)
    assert response.status_code == 400
    assert set(response.json()["fields"]) == {"title", "key"}


def test_song_in_a_setlist_is_not_deleted(device: Device, song: Song) -> None:
    """A song used by a setlist is protected."""
    Setlist.objects.create(date="2026-11-01").items.create(song=song)
    assert device.call("DELETE", "song", song.pk).status_code == 409
    assert Song.objects.filter(pk=song.pk).exists()


@pytest.mark.parametrize(
    ("method", "name"),
    [
        ("POST", "songs"),
        ("PUT", "song"),
        ("DELETE", "song"),
        ("POST", "setlists"),
        ("PUT", "setlist"),
        ("DELETE", "setlist"),
        ("GET", "users"),
        ("POST", "users"),
        ("PUT", "user"),
    ],
)
def test_reader_only_reads(
    reader_device: Device, method: str, name: str
) -> None:
    """A reader cannot change anything nor see the users."""
    args = [] if name.endswith("s") else [1]
    response = reader_device.call(method, name, *args, body={})
    assert response.status_code == 403


def test_editor_replaces_the_songs_of_a_setlist(
    device: Device, song: Song
) -> None:
    """Songs are stored in the order they were sent."""
    other = Song.objects.create(title="Aclame", key="D", content="D")
    body: dict[str, Any] = {
        "date": "2026-11-01",
        "description": "Manhã",
        "items": [{"song": song.pk, "semitones": 2}],
    }
    pk = device.call("POST", "setlists", body=body).json()["id"]
    body["items"] = [
        {"song": other.pk, "semitones": 0},
        {"song": song.pk, "semitones": -2},
        {"song": other.pk, "semitones": 1},
    ]
    response = device.call("PUT", "setlist", pk, body=body)
    items = Setlist.objects.get(pk=pk).items.all()
    assert response.json()["items"] == body["items"]
    assert [item.position for item in items] == [1, 2, 3]
    assert device.call("DELETE", "setlist", pk).status_code == 204


@pytest.mark.parametrize(
    "changes",
    [
        {"date": "amanhã"},
        {"items": None},
        {"items": ["x"]},
        {"items": [{"song": 99999, "semitones": 0}]},
        {"items": [{"song": None, "semitones": 9}]},
    ],
)
def test_invalid_setlist_changes_nothing(
    device: Device, song: Song, changes: dict[str, Any]
) -> None:
    """A refused setlist keeps the songs it had."""
    setlist = Setlist.objects.create(date="2026-11-01")
    setlist.items.create(song=song, position=1)
    body = {"date": "2026-12-01", "description": "", "items": []} | changes
    response = device.call("PUT", "setlist", setlist.pk, body=body)
    setlist.refresh_from_db()
    assert response.status_code == 400
    assert str(setlist.date) == "2026-11-01"
    assert setlist.items.count() == 1


def test_admin_manages_users(manager_device: Device) -> None:
    """An administrator creates a user and changes the level."""
    body = {
        "username": "joao",
        "first_name": "João",
        "password1": "Teclado-2026!",
        "password2": "Teclado-2026!",
        "role": "reader",
    }
    pk = manager_device.call("POST", "users", body=body).json()["id"]
    changes = {
        "username": "joao",
        "first_name": "João",
        "role": "editor",
        "is_active": False,
        "new_password": "",
    }
    data = manager_device.call("PUT", "user", pk, body=changes).json()
    listed = manager_device.call("GET", "users").json()["users"]
    assert data["role"] == "editor"
    assert data["is_active"] is False
    assert User.objects.get(pk=pk).check_password("Teclado-2026!")
    assert {item["username"] for item in listed} == {"gestor", "joao"}


def test_admin_does_not_edit_a_superuser(manager_device: Device) -> None:
    """Only a superuser edits another superuser."""
    root = User.objects.create_superuser("raiz", password=PASSWORD)
    body = {"username": "raiz", "new_password": "Violao-2026!"}
    response = manager_device.call("PUT", "user", root.pk, body=body)
    root.refresh_from_db()
    assert response.status_code == 403
    assert root.check_password(PASSWORD)


def test_admin_keeps_own_level_and_access(
    manager_device: Device, manager: User
) -> None:
    """Changing the own password here does not disconnect the device."""
    body = {
        "username": "gestor",
        "first_name": "",
        "role": "reader",
        "is_active": False,
        "new_password": "Violao-2026!",
    }
    response = manager_device.call("PUT", "user", manager.pk, body=body)
    manager.refresh_from_db()
    assert response.status_code == 200
    assert UserService.role_of(manager) == Role.ADMIN
    assert manager.is_active
    assert manager_device.call("GET", "users").status_code == 200


def test_invalid_json_is_refused(device: Device) -> None:
    """A body that is not a JSON object returns a readable error."""
    for body in ("texto", [1]):
        assert device.call("POST", "songs", body=body).status_code == 400
    assert device.call("PATCH", "songs").status_code == 405
