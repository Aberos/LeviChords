"""Check the chord sheet cases shared with the Android app.

The app transposes the sheets on the tablet with its own code. Both sides
read the same file, so a rule changed in only one of them breaks a test.
"""

from pathlib import Path

import pytest
from django.conf import settings

from apps.songs.chords import parse_sheet, transpose_key

CASES_FILE = Path(settings.BASE_DIR) / "android" / "test" / "sheet_cases.tsv"
ESCAPES = (("\\n", "\n"), ("\\r", "\r"), ("\\t", "\t"))


def _unescape(text: str) -> str:
    """Return the text with the line breaks and tabs of the case."""
    for escaped, character in ESCAPES:
        text = text.replace(escaped, character)
    return text


def _cases() -> list[list[str]]:
    """Return the columns of every case of the file."""
    content = CASES_FILE.read_text(encoding="utf-8")
    return [line.split("\t") for line in content.split("\n") if line]


@pytest.mark.parametrize("case", _cases())
def test_site_agrees_with_the_app(case: list[str]) -> None:
    """The site gives the key and the lines expected from the app."""
    semitones, key, expected_key, text, expected = case
    lines = parse_sheet(_unescape(text), int(semitones), key)
    shown = "\n".join(f"{line.kind.name}:{line.text}" for line in lines)
    assert transpose_key(key, int(semitones)) == expected_key
    assert shown == _unescape(expected)
