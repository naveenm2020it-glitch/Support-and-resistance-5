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


def test_csv_valid_with_nse_title_preamble():
    payload = (b'Participant wise Open Interest as on Nov 26,2026"",,,,,\n'
               b"Client Type,Future Index Long\nFII,1000\n")
    result = validate_csv_bytes(payload, _spec("participant_oi"))
    assert result.ok and result.rows == 1 and "header_row_index=1" in result.diagnostic


def test_csv_rejects_html():
    assert not validate_csv_bytes(b"<html>not a report</html>", _spec("participant_oi")).ok


def test_csv_rejects_header_only():
    result = validate_csv_bytes(b"Client Type,Future Index Long\n", _spec("participant_oi"))
    assert not result.ok and result.rows == 0


def test_mto_validates_actual_seven_field_nse_record():
    mto = ("10,MTO,26112026,123456,2\n"
           "20,1,RELIANCE,EQ,1000,800,80.00\n")
    result = validate_mto_bytes(mto.encode(), _spec("security_deliverable"))
    assert result.ok and result.rows == 1
    assert "first_type20_rows=" in result.diagnostic and "RELIANCE" in result.diagnostic


def test_mto_rejects_missing_security_rows():
    mto = "10,MTO,26112026,123456,0\n"
    result = validate_mto_bytes(mto.encode(), _spec("security_deliverable"))
    assert not result.ok and "no record-type 20" in " ".join(result.errors)


def test_mto_rejects_short_type20_record():
    mto = "20,1,RELIANCE\n"
    result = validate_mto_bytes(mto.encode(), _spec("security_deliverable"))
    assert not result.ok and "seven-field NSE layout" in " ".join(result.errors)
