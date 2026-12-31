"""URL routes for the JSON API."""

from django.urls import path

from apps.api import views

app_name = "api"

urlpatterns = [
    path("session/", views.SessionView.as_view(), name="session"),
    path(
        "session/current/",
        views.CurrentSessionView.as_view(),
        name="current-session",
    ),
    path("me/", views.ProfileView.as_view(), name="profile"),
    path("me/password/", views.PasswordView.as_view(), name="password"),
    path("sync/", views.SyncView.as_view(), name="sync"),
    path("songs/", views.SongsView.as_view(), name="songs"),
    path("songs/<int:pk>/", views.SongView.as_view(), name="song"),
    path("setlists/", views.SetlistsView.as_view(), name="setlists"),
    path("setlists/<int:pk>/", views.SetlistView.as_view(), name="setlist"),
    path("users/", views.UsersView.as_view(), name="users"),
    path("users/<int:pk>/", views.UserView.as_view(), name="user"),
]
