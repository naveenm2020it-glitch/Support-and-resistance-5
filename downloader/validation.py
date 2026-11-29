"""Strict response validation: ZIP integrity, CSV headers, row count and HTML detection."""
import csv
import io
import zipfile
from dataclasses import dataclass, field
from typing import List, Sequence


HTML_PREFIXES = (b"<!DOCTYPE", b"<html", b"<HTML", b"<?xml")


@dataclass
class ValidationResult:
    ok: bool
    errors: List[str] = field(default_factory=list)
    rows: int = 0
    header: str = ""
    member_name: str = ""

    def add(self, message: str) -> None:
        self.errors.append(message)
        self.ok = False


def _looks_like_html(data: bytes) -> bool:
    head = data.lstrip()[:64]
    return any(head.startswith(prefix) for prefix in HTML_PREFIXES)


def _check_csv_text(text: str, required_tokens: Sequence[str], result: ValidationResult) -> None:
    if not text.strip():
        result.add("empty CSV payload")
        return

    try:
        dialect = csv.Sniffer().sniff(text[:8192], delimiters=",;\\t|")
    except csv.Error:
        dialect = csv.excel

    reader = csv.reader(io.StringIO(text), dialect)
    try:
        header = next(reader)
    except StopIteration:
        result.add("empty CSV")
        return

    result.header = ",".join(part.strip() for part in header)[:300]
    joined = " ".join(part.strip() for part in header)
    missing = [token for token in required_tokens if token not in joined]
    if missing:
        result.add(f"missing header tokens: {missing}")

    rows = sum(1 for row in reader if any(cell.strip() for cell in row))
    result.rows = rows
    if rows < 1:
        result.add("CSV has a header but zero data rows")


def validate_zip_bytes(data: bytes, spec) -> ValidationResult:
    result = ValidationResult(ok=True)
    if _looks_like_html(data):
        result.add("payload is HTML/XML, not ZIP (possible NSE error response)")
        return result
    if not data.startswith(b"PK"):
        result.add("missing ZIP magic bytes")
        return result

    try:
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            bad_member = archive.testzip()
            if bad_member is not None:
                result.add(f"corrupt ZIP member: {bad_member}")
                return result

            csv_members = [name for name in archive.namelist() if name.lower().endswith(".csv")]
            if not csv_members:
                result.add("ZIP contains no .csv member")
                return result

            member = csv_members[0]
            result.member_name = member
            csv_text = archive.read(member).decode("utf-8-sig", errors="replace")
            _check_csv_text(csv_text, spec.required_header_tokens, result)
            if result.rows < spec.min_rows:
                result.add(f"rows {result.rows} < required {spec.min_rows}")
    except (zipfile.BadZipFile, OSError, RuntimeError) as exc:
        result.add(f"ZIP validation error: {exc}")

    return result


def validate_csv_bytes(data: bytes, spec) -> ValidationResult:
    result = ValidationResult(ok=True)
    if _looks_like_html(data):
        result.add("payload is HTML/XML, not CSV (possible NSE error response)")
        return result

    csv_text = data.decode("utf-8-sig", errors="replace")
    _check_csv_text(csv_text, spec.required_header_tokens, result)
    if result.rows < spec.min_rows:
        result.add(f"rows {result.rows} < required {spec.min_rows}")
    return result
