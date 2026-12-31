import django.db.models.deletion
from django.conf import settings
from django.db import migrations, models


class Migration(migrations.Migration):

    initial = True

    dependencies = [
        migrations.swappable_dependency(settings.AUTH_USER_MODEL),
    ]

    operations = [
        migrations.CreateModel(
            name="DeviceToken",
            fields=[
                (
                    "id",
                    models.BigAutoField(
                        auto_created=True,
                        primary_key=True,
                        serialize=False,
                        verbose_name="ID",
                    ),
                ),
                (
                    "digest",
                    models.CharField(
                        max_length=64,
                        unique=True,
                        verbose_name="resumo do token",
                    ),
                ),
                (
                    "auth_hash",
                    models.CharField(
                        max_length=128, verbose_name="resumo da senha"
                    ),
                ),
                (
                    "device",
                    models.CharField(
                        blank=True, max_length=100, verbose_name="aparelho"
                    ),
                ),
                (
                    "created_at",
                    models.DateTimeField(
                        auto_now_add=True, verbose_name="criado em"
                    ),
                ),
                (
                    "last_used_at",
                    models.DateTimeField(verbose_name="usado em"),
                ),
                (
                    "user",
                    models.ForeignKey(
                        on_delete=django.db.models.deletion.CASCADE,
                        related_name="device_tokens",
                        to=settings.AUTH_USER_MODEL,
                        verbose_name="usuário",
                    ),
                ),
            ],
            options={
                "verbose_name": "aparelho conectado",
                "verbose_name_plural": "aparelhos conectados",
                "ordering": ["-last_used_at"],
            },
        ),
    ]
