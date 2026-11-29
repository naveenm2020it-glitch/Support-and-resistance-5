import io
import zipfile

from downloader.config import SOURCES
from downloader.validation import validate_csv_bytes, validate_zip_bytes


def _spec(key):
    return next(source for source in SOURCES if source.key == key)


def _zip_with_csv(text: str) -> bytes:
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        archive.writestr("report.csv", text)
    return buffer.getvalue()


def test_zip_valid():
    csv_text = "TckrSymb,ClsPric,TtlTradgVol\nRELIANCE,2500,100\n"
    result = validate_zip_bytes(_zip_with_csv(csv_text), _spec("cm_udiff"))
    assert result.ok
    assert result.rows == 1
    assert result.member_name == "report.csv"


def test_zip_rejects_html():
    result = validate_zip_bytes(b"<!DOCTYPE html><html>error</html>", _spec("cm_udiff"))
    assert not result.ok
    assert "HTML" in " ".join(result.errors)


def test_zip_missing_header_token():
    csv_text = "TckrSymb,ClsPric\nRELIANCE,2500\n"
    result = validate_zip_bytes(_zip_with_csv(csv_text), _spec("cm_udiff"))
    assert not result.ok
    assert "TtlTradgVol" in " ".join(result.errors)


def test_csv_valid():
    csv_text = "Client Type,Future Index Long\nFII,1000\n"
    result = validate_csv_bytes(csv_text.encode(), _spec("participant_oi"))
    assert result.ok
    assert result.rows == 1


def test_csv_rejects_html():
    result = validate_csv_bytes(b"<html>not a report</html>", _spec("participant_oi"))
    assert not result.ok


def test_csv_rejects_header_only():
    result = validate_csv_bytes(
        b"Client Type,Future Index Long\n",
        _spec("participant_oi"),
    )
    assert not result.ok
    assert result.rows == 0
