"""Models for the devices that access the API."""

from django.contrib.auth.models import User
from django.db import models


class DeviceToken(models.Model):
    """Access of one device, stored without the token itself."""

    user = models.ForeignKey(
        User,
        on_delete=models.CASCADE,
        related_name="device_tokens",
        verbose_name="usuário",
    )
    digest = models.CharField("resumo do token", max_length=64, unique=True)
    auth_hash = models.CharField("resumo da senha", max_length=128)
    device = models.CharField("aparelho", max_length=100, blank=True)
    created_at = models.DateTimeField("criado em", auto_now_add=True)
    last_used_at = models.DateTimeField("usado em")

    class Meta:
        """Model options."""

        ordering = ["-last_used_at"]
        verbose_name = "aparelho conectado"
        verbose_name_plural = "aparelhos conectados"

    def __str__(self) -> str:
        """Return the user followed by the device."""
        return f"{self.user} – {self.device or 'aparelho'}"
