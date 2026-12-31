"""Conversion of models into the JSON sent to the app."""

from typing import Any

from django.contrib.auth.models import User

from apps.setlists.models import Setlist
from apps.songs.models import Song
from apps.users.roles import ADMIN_PERMISSIONS
from apps.users.services import UserService


def song_version(song: Song) -> str:
    """Return a value that changes every time the song is saved."""
    return song.updated_at.isoformat()


def song_data(song: Song) -> dict[str, Any]:
    """Return a song with its chord sheet."""
    return {
        "id": song.pk,
        "version": song_version(song),
        "title": song.title,
        "artist": song.artist,
        "key": song.key,
        "content": song.content,
    }


def setlist_data(setlist: Setlist) -> dict[str, Any]:
    """Return a setlist with its ordered songs."""
    return {
        "id": setlist.pk,
        "date": setlist.date.isoformat(),
        "description": setlist.description,
        "items": [
            {"song": item.song_id, "semitones": item.semitones}
            for item in setlist.items.all()
        ],
    }


def account_data(account: User, acting_user: User) -> dict[str, Any]:
    """Return a user as shown in the list of users."""
    role = UserService.role_of(account)
    return {
        "id": account.pk,
        "username": account.username,
        "first_name": account.first_name,
        "role": role.value if role else "",
        "is_active": account.is_active,
        "is_superuser": account.is_superuser,
        "can_edit": UserService.can_edit(acting_user, account),
    }


def profile_data(user: User) -> dict[str, Any]:
    """Return the logged user with what they are allowed to do."""
    data = account_data(user, user)
    data["permissions"] = [
        name for name in ADMIN_PERMISSIONS if user.has_perm(name)
    ]
    return data
