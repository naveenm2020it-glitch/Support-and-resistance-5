import io
import zipfile

from downloader.config import SOURCES
from downloader.validation import validate_csv_bytes, validate_mto_bytes, validate_zip_bytes


def _spec(key):
    return next(source for source in SOURCES if source.key == key)


def _zip_with_csv(text: str) -> bytes:
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        archive.writestr("report.csv", text)
    return buffer.getvalue()


def test_zip_valid():
    result = validate_zip_bytes(_zip_with_csv("TckrSymb,ClsPric,TtlTradgVol\nRELIANCE,2500,100\n"), _spec("cm_udiff"))
    assert result.ok and result.rows == 1 and result.member_name == "report.csv"


def test_zip_rejects_html():
    result = validate_zip_bytes(b"<!DOCTYPE html><html>error</html>", _spec("cm_udiff"))
    assert not result.ok and "HTML" in " ".join(result.errors)


def test_zip_missing_header_token():
    result = validate_zip_bytes(_zip_with_csv("TckrSymb,ClsPric\nRELIANCE,2500\n"), _spec("cm_udiff"))
    assert not result.ok and "TtlTradgVol" in " ".join(result.errors)


def test_csv_valid():
    result = validate_csv_bytes(b"Client Type,Future Index Long\nFII,1000\n", _spec("participant_oi"))
    assert result.ok and result.rows == 1


def test_csv_rejects_html():
    assert not validate_csv_bytes(b"<html>not a report</html>", _spec("participant_oi")).ok


def test_csv_rejects_header_only():
    result = validate_csv_bytes(b"Client Type,Future Index Long\n", _spec("participant_oi"))
    assert not result.ok and result.rows == 0


def test_mto_validates_official_record_layout():
    mto = ("10,MTO,26112026,123456,2\n"
           "10,26-NOV-2026,N,123,26-NOV-2026\n"
           "20,1,RELIANCE,1000,800,80.00\n"
           "20,2,TCS,2000,1500,75.00\n")
    result = validate_mto_bytes(mto.encode(), _spec("security_deliverable"))
    assert result.ok and result.rows == 2


def test_mto_rejects_missing_security_rows():
    mto = "10,MTO,26112026,123456,0\n10,26-NOV-2026,N,123,26-NOV-2026\n"
    result = validate_mto_bytes(mto.encode(), _spec("security_deliverable"))
    assert not result.ok and "no record-type 20" in " ".join(result.errors)
