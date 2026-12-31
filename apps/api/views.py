"""Views of the JSON API used by the Android app."""

from django.contrib.auth.forms import AuthenticationForm, PasswordChangeForm
from django.contrib.auth.models import User
from django.db.models import ProtectedError
from django.http import HttpRequest, HttpResponse, JsonResponse
from django.shortcuts import get_object_or_404
from django.utils.decorators import method_decorator
from django.views.decorators.gzip import gzip_page

from apps.api.base import ApiView, created, no_content, read_body
from apps.api.errors import ApiError, form_error
from apps.api.serializers import (
    account_data,
    profile_data,
    setlist_data,
    song_data,
    song_version,
)
from apps.api.services import LoginGuard, TokenService
from apps.api.writers import SetlistWriter
from apps.setlists.models import Setlist
from apps.setlists.repository import SetlistRepository
from apps.songs.forms import SongForm
from apps.songs.models import Song
from apps.users.forms import ProfileForm, UserCreateForm, UserUpdateForm
from apps.users.repository import UserRepository
from apps.users.roles import Role
from apps.users.services import UserService

MAX_SONGS_PER_REQUEST = 100


class SessionView(ApiView):
    """Connect a device."""

    public = True

    def post(self, request: HttpRequest) -> HttpResponse:
        """Check the user and password and return the device token."""
        body = read_body(request)
        guard = LoginGuard(request, str(body.get("username", "")))
        if guard.is_blocked():
            raise ApiError(
                429, "Muitas tentativas. Aguarde 15 minutos e tente de novo."
            )
        form = AuthenticationForm(request, data=body)
        if not form.is_valid():
            guard.register_failure()
            raise form_error(form)
        guard.clear()
        user = form.get_user()
        assert isinstance(user, User)
        token = TokenService.issue(user, str(body.get("device", "")))
        return created({"token": token, "user": profile_data(user)})


class CurrentSessionView(ApiView):
    """Disconnect the device in use."""

    def delete(self, request: HttpRequest) -> HttpResponse:
        """Make the token of this device stop working."""
        self.access.delete()
        return no_content()


class ProfileView(ApiView):
    """Show and change the logged user."""

    def put(self, request: HttpRequest) -> HttpResponse:
        """Change the name shown on the site."""
        form = ProfileForm(read_body(request), instance=self.user)
        if not form.is_valid():
            raise form_error(form)
        return JsonResponse(profile_data(form.save()))


class PasswordView(ApiView):
    """Change the password of the logged user."""

    def put(self, request: HttpRequest) -> HttpResponse:
        """Change the password, keeping only this device connected."""
        form = PasswordChangeForm(self.user, read_body(request))
        if not form.is_valid():
            raise form_error(form)
        TokenService.keep_after_password_change(self.access, form.save())
        return no_content()


@method_decorator(gzip_page, "get")
class SyncView(ApiView):
    """Tell the app what it needs to be equal to the site."""

    permissions = {"get": "setlists.view_setlist"}

    def get(self, request: HttpRequest) -> HttpResponse:
        """Return every setlist and the version of every song.

        The app downloads only the songs whose version it does not have,
        and forgets everything that is not listed here.
        """
        if not self.user.has_perm("songs.view_song"):
            raise ApiError(403, "Seu nível de acesso não permite isso.")
        setlists = SetlistRepository.with_songs()
        songs = Song.objects.only("pk", "updated_at")
        return JsonResponse(
            {
                "user": profile_data(self.user),
                "setlists": [setlist_data(setlist) for setlist in setlists],
                "songs": [
                    {"id": song.pk, "version": song_version(song)}
                    for song in songs
                ],
            }
        )


@method_decorator(gzip_page, "get")
class SongsView(ApiView):
    """Download songs in batches and create new ones."""

    permissions = {"get": "songs.view_song", "post": "songs.add_song"}

    def get(self, request: HttpRequest) -> HttpResponse:
        """Return the songs of the ``ids`` parameter that exist."""
        raw = [part for part in request.GET.get("ids", "").split(",") if part]
        if not all(part.isdecimal() for part in raw):
            raise ApiError(400, "Os dados enviados são inválidos.")
        if len(raw) > MAX_SONGS_PER_REQUEST:
            raise ApiError(
                400, f"Peça até {MAX_SONGS_PER_REQUEST} músicas por vez."
            )
        songs = Song.objects.filter(pk__in=[int(part) for part in raw])
        return JsonResponse({"songs": [song_data(song) for song in songs]})

    def post(self, request: HttpRequest) -> HttpResponse:
        """Create a song."""
        form = SongForm(read_body(request))
        if not form.is_valid():
            raise form_error(form)
        return created(song_data(form.save()))


class SongView(ApiView):
    """Show, change and delete a song."""

    permissions = {
        "get": "songs.view_song",
        "put": "songs.change_song",
        "delete": "songs.delete_song",
    }

    def get(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Return the song."""
        return JsonResponse(song_data(get_object_or_404(Song, pk=pk)))

    def put(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Change the song."""
        song = get_object_or_404(Song, pk=pk)
        form = SongForm(read_body(request), instance=song)
        if not form.is_valid():
            raise form_error(form)
        return JsonResponse(song_data(form.save()))

    def delete(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Delete a song that is not used by any setlist."""
        try:
            get_object_or_404(Song, pk=pk).delete()
        except ProtectedError as error:
            raise ApiError(
                409,
                "Esta música está em um repertório e não pode ser excluída.",
            ) from error
        return no_content()


class SetlistsView(ApiView):
    """Create setlists."""

    permissions = {"post": "setlists.add_setlist"}

    def post(self, request: HttpRequest) -> HttpResponse:
        """Create a setlist with its songs."""
        setlist = SetlistWriter.save(read_body(request), Setlist())
        return created(setlist_data(setlist))


class SetlistView(ApiView):
    """Show, change and delete a setlist."""

    permissions = {
        "get": "setlists.view_setlist",
        "put": "setlists.change_setlist",
        "delete": "setlists.delete_setlist",
    }

    def get(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Return the setlist with its songs."""
        setlist = get_object_or_404(SetlistRepository.with_songs(), pk=pk)
        return JsonResponse(setlist_data(setlist))

    def put(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Replace the data and the songs of the setlist."""
        setlist = get_object_or_404(Setlist, pk=pk)
        return JsonResponse(
            setlist_data(SetlistWriter.save(read_body(request), setlist))
        )

    def delete(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Delete the setlist, keeping its songs."""
        get_object_or_404(Setlist, pk=pk).delete()
        return no_content()


class UsersView(ApiView):
    """List and create users."""

    permissions = {"get": "auth.view_user", "post": "auth.add_user"}

    def get(self, request: HttpRequest) -> HttpResponse:
        """Return every user with their access level."""
        accounts = UserRepository.list_with_groups()
        return JsonResponse(
            {"users": [account_data(item, self.user) for item in accounts]}
        )

    def post(self, request: HttpRequest) -> HttpResponse:
        """Create a user with an access level."""
        form = UserCreateForm(read_body(request))
        if not form.is_valid():
            raise form_error(form)
        return created(account_data(UserService.save(form), self.user))


class UserView(ApiView):
    """Show and change a user."""

    permissions = {"get": "auth.change_user", "put": "auth.change_user"}

    def get(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Return the user."""
        return JsonResponse(account_data(self._account(pk), self.user))

    def put(self, request: HttpRequest, pk: int) -> HttpResponse:
        """Change the user, the level and optionally the password."""
        account = self._account(pk)
        form = UserUpdateForm(
            read_body(request),
            instance=account,
            acting_user=self.user,
            initial={"role": UserService.role_of(account) or Role.READER},
        )
        if not form.is_valid():
            raise form_error(form)
        saved = UserService.save(form)
        if saved.pk == self.user.pk:
            TokenService.keep_after_password_change(self.access, saved)
        return JsonResponse(
            account_data(get_object_or_404(User, pk=saved.pk), self.user)
        )

    def _account(self, pk: int) -> User:
        """Return the user, unless the logged one may not edit them."""
        account = get_object_or_404(User, pk=pk)
        if not UserService.can_edit(self.user, account):
            raise ApiError(403, "Seu nível de acesso não permite isso.")
        return account
