"""Errors that become JSON responses."""

from typing import Any

from django.forms import BaseForm
from django.http import JsonResponse


class ApiError(Exception):
    """Error with a status and a message shown to the user."""

    def __init__(
        self,
        status: int,
        message: str,
        fields: dict[str, list[str]] | None = None,
    ) -> None:
        """Store the response data of the error."""
        super().__init__(message)
        self.status = status
        self.message = message
        self.fields = fields or {}

    def response(self) -> JsonResponse:
        """Return the error as JSON."""
        payload: dict[str, Any] = {"error": self.message}
        if self.fields:
            payload["fields"] = self.fields
        return JsonResponse(payload, status=self.status)


def form_error(form: BaseForm) -> ApiError:
    """Return the validation errors of a form, grouped by field."""
    fields = {
        name: [str(message) for message in messages]
        for name, messages in form.errors.items()
        if name != "__all__"
    }
    general = [str(message) for message in form.non_field_errors()]
    message = " ".join(general) or "Confira os campos destacados."
    return ApiError(400, message, fields)
