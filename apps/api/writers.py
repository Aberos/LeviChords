"""Validation of the setlists sent by the app."""

from typing import Any

from apps.api.errors import ApiError, form_error
from apps.setlists.forms import SetlistForm, SetlistItemForm
from apps.setlists.models import Setlist, SetlistItem
from apps.setlists.services import SetlistService

INVALID_DATA = "Os dados enviados são inválidos."


class SetlistWriter:
    """Save a setlist from JSON with the same rules of the site forms."""

    @staticmethod
    def save(body: dict[str, Any], setlist: Setlist) -> Setlist:
        """Save the setlist only when it and every song are valid."""
        form = SetlistForm(body, instance=setlist)
        if not form.is_valid():
            raise form_error(form)
        rows = body.get("items")
        if not isinstance(rows, list):
            raise ApiError(400, INVALID_DATA)
        items = [
            SetlistWriter._item(number, row)
            for number, row in enumerate(rows, start=1)
        ]
        return SetlistService.save_with_items(form, items)

    @staticmethod
    def _item(number: int, row: Any) -> SetlistItem:
        """Return the unsaved song of a row, counted from one."""
        if not isinstance(row, dict):
            raise ApiError(400, INVALID_DATA)
        form = SetlistItemForm(row)
        if not form.is_valid():
            details = " ".join(
                str(message)
                for messages in form.errors.values()
                for message in messages
            )
            message = f"Música {number}: {details}"
            raise ApiError(400, message, {"items": [message]})
        return form.save(commit=False)
