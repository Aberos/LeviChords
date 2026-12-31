"""Admin configuration for the api app."""

from django.contrib import admin
from django.http import HttpRequest

from apps.api.models import DeviceToken


@admin.register(DeviceToken)
class DeviceTokenAdmin(admin.ModelAdmin[DeviceToken]):
    """List the connected devices, so a lost one can be disconnected."""

    list_display = ["user", "device", "created_at", "last_used_at"]
    fields = ["user", "device", "created_at", "last_used_at"]
    readonly_fields = ["user", "device", "created_at", "last_used_at"]

    def has_add_permission(self, request: HttpRequest) -> bool:
        """Devices are only added by logging in."""
        return False
