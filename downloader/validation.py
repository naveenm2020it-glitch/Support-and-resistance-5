"""Strict response validation for NSE CSV, ZIP and record-oriented MTO files."""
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
    diagnostic: str = ""

    def add(self, message: str) -> None:
        self.errors.append(message)
        self.ok = False


def _looks_like_html(data: bytes) -> bool:
    head = data.lstrip()[:64]
    return any(head.startswith(prefix) for prefix in HTML_PREFIXES)


def _dialect(text: str):
    try:
        return csv.Sniffer().sniff(text[:8192], delimiters=",;\t|")
    except csv.Error:
        return csv.excel


def _sample_lines(text: str, limit: int = 5) -> str:
    return "\n".join(line[:500] for line in text.splitlines()[:limit])[:2200]


def _check_csv_text(text: str, required_tokens: Sequence[str], result: ValidationResult) -> None:
    if not text.strip():
        result.add("empty CSV payload")
        return

    dialect = _dialect(text)
    rows = list(csv.reader(io.StringIO(text), dialect))
    header_index = None
    for index, row in enumerate(rows[:15]):
        joined = " ".join(part.strip() for part in row)
        if all(token in joined for token in required_tokens):
            header_index = index
            break

    if header_index is None:
        result.header = ",".join(part.strip() for part in (rows[0] if rows else []))[:500]
        result.add(f"required column header not found in first 15 rows: {list(required_tokens)}")
        result.diagnostic = (
            f"delimiter={repr(dialect.delimiter)}\\n"
            f"first_data_rows={_sample_lines(text, 8)}"
        )[:3000]
        return

    header = rows[header_index]
    result.header = ",".join(part.strip() for part in header)[:500]
    data_rows = [row for row in rows[header_index + 1:] if any(cell.strip() for cell in row)]
    result.rows = len(data_rows)
    result.diagnostic = (
        f"delimiter={repr(dialect.delimiter)}\\n"
        f"header_row_index={header_index}\\n"
        f"parsed_header={result.header}\\n"
        f"first_data_rows={repr(data_rows[:3])[:1800]}"
    )[:3000]
    if result.rows < 1:
        result.add("CSV has a header but zero data rows")

def _check_mto_text(text: str, result: ValidationResult) -> None:
    """Validate NSE MTO type-20 records: security code is split into two fields."""
    if not text.strip():
        result.add("empty MTO payload")
        return

    sample = "\\n".join(text.splitlines()[:30])
    dialect = _dialect(sample)
    parsed = list(csv.reader(io.StringIO(text), dialect))
    data_rows = [
        [cell.strip() for cell in row]
        for row in parsed
        if row and row[0].strip().lstrip("\\ufeff") == "20"
    ]

    result.header = "MTO type-20: record type, serial, security code, series, traded qty, deliverable qty, delivery percent"
    result.rows = len(data_rows)
    result.diagnostic = (
        f"delimiter={repr(dialect.delimiter)}\\n"
        f"first_lines={_sample_lines(text, 8)}\\n"
        f"first_type20_rows={repr(data_rows[:3])[:1800]}"
    )[:3000]
    if not data_rows:
        result.add("MTO contains no record-type 20 security data rows")
        return

    def is_number(value: str) -> bool:
        try:
            float(value.replace(",", "").strip())
            return True
        except ValueError:
            return False

    malformed = [
        row for row in data_rows[:100]
        if len(row) != 7 or not row[2] or not row[3]
        or not is_number(row[4]) or not is_number(row[5]) or not is_number(row[6])
    ]
    if malformed:
        result.add(
            "MTO type-20 rows do not match the seven-field NSE layout "
            "(security code, series, traded quantity, deliverable quantity, delivery percent); "
            f"sample field counts={[len(row) for row in malformed[:5]]}"
        )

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
    _check_csv_text(data.decode("utf-8-sig", errors="replace"), spec.required_header_tokens, result)
    if result.rows < spec.min_rows:
        result.add(f"rows {result.rows} < required {spec.min_rows}")
    return result


def validate_mto_bytes(data: bytes, spec) -> ValidationResult:
    result = ValidationResult(ok=True)
    if _looks_like_html(data):
        result.add("payload is HTML/XML, not an MTO DAT report")
        return result
    _check_mto_text(data.decode("utf-8-sig", errors="replace"), result)
    if result.rows < spec.min_rows:
        result.add(f"rows {result.rows} < required {spec.min_rows}")
    return result
