"""Services for device access and login protection."""

import hashlib
import secrets
from datetime import timedelta

from django.contrib.auth.models import User
from django.core.cache import cache
from django.http import HttpRequest
from django.utils import timezone
from django.utils.crypto import constant_time_compare

from apps.api.models import DeviceToken

TOKEN_BYTES = 32
IDLE_LIMIT = timedelta(days=90)
USAGE_PRECISION = timedelta(hours=1)
MAX_LOGIN_FAILURES = 10
LOGIN_BLOCK_SECONDS = 15 * 60


class TokenService:
    """Service class for the tokens that identify each device."""

    @staticmethod
    def _digest(token: str) -> str:
        """Return the value stored in place of the token."""
        return hashlib.sha256(token.encode()).hexdigest()

    @staticmethod
    def issue(user: User, device: str) -> str:
        """Create the access of a device and return its token."""
        token = secrets.token_urlsafe(TOKEN_BYTES)
        DeviceToken.objects.create(
            user=user,
            digest=TokenService._digest(token),
            auth_hash=user.get_session_auth_hash(),
            device=device[:100],
            last_used_at=timezone.now(),
        )
        return token

    @staticmethod
    def authenticate(token: str) -> DeviceToken | None:
        """Return the device of a token that is still valid.

        Like the site sessions, a token stops working when the user is
        deactivated or has the password changed anywhere.
        """
        access = (
            DeviceToken.objects.select_related("user")
            .filter(digest=TokenService._digest(token))
            .first()
        )
        if access is None:
            return None
        now = timezone.now()
        password_kept = constant_time_compare(
            access.auth_hash, access.user.get_session_auth_hash()
        )
        expired = now - access.last_used_at > IDLE_LIMIT
        if not access.user.is_active or not password_kept or expired:
            access.delete()
            return None
        if now - access.last_used_at > USAGE_PRECISION:
            access.last_used_at = now
            access.save(update_fields=["last_used_at"])
        return access

    @staticmethod
    def keep_after_password_change(access: DeviceToken, user: User) -> None:
        """Keep connected the device that changed the password."""
        access.auth_hash = user.get_session_auth_hash()
        access.save(update_fields=["auth_hash"])


class LoginGuard:
    """Block repeated login failures of a user from the same address."""

    def __init__(self, request: HttpRequest, username: str) -> None:
        """Identify the attempts by the user name and client address."""
        forwarded = request.headers.get("X-Forwarded-For", "")
        address = forwarded.split(",")[-1].strip() or request.META.get(
            "REMOTE_ADDR", ""
        )
        identity = f"{address}|{username.strip().lower()}"
        digest = hashlib.sha256(identity.encode()).hexdigest()
        self._key = f"api-login-failures:{digest}"

    def is_blocked(self) -> bool:
        """Tell whether there were too many recent failures."""
        return int(cache.get(self._key, 0)) >= MAX_LOGIN_FAILURES

    def register_failure(self) -> None:
        """Count one more failure."""
        if not cache.add(self._key, 1, LOGIN_BLOCK_SECONDS):
            cache.incr(self._key)

    def clear(self) -> None:
        """Forget the failures after a successful login."""
        cache.delete(self._key)
