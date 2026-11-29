"""Stage 1 NSE downloader: resolve a recent weekday, fetch five sources, validate and package."""
import argparse
import json
import logging
import sys
import tempfile
from datetime import date, datetime, timedelta
from pathlib import Path
from zoneinfo import ZoneInfo

import requests

from .config import SOURCES
from .packaging import build_daily_zip
from .retry import fetch_with_retry
from .validation import validate_csv_bytes, validate_mto_bytes, validate_zip_bytes

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("nse_downloader")


def candidate_dates(target: date, lookback: int = 5):
    """Return target and earlier weekdays; NSE holidays are intentionally not modelled."""
    candidates = []
    current = target
    while len(candidates) < lookback:
        if current.weekday() < 5:
            candidates.append(current)
        current -= timedelta(days=1)
    return candidates


def download_one(session, spec, trade_date: date, raw_dir: Path):
    """Try configured templates in order and save bytes only after validation succeeds."""
    last_error = None
    last_url = ""
    last_diagnostic = ""
    last_response_meta = {}
    for template in spec.url_templates:
        url = template.format(
            yyyymmdd=trade_date.strftime("%Y%m%d"),
            ddmmyyyy=trade_date.strftime("%d%m%Y"),
        )
        last_url = url
        try:
            response = fetch_with_retry(session, url)
        except Exception as exc:
            last_error = f"{url} -> {type(exc).__name__}: {exc}"
            log.warning("%s: fetch failed: %s", spec.key, last_error)
            continue

        data = response.content
        validation = (
            validate_zip_bytes(data, spec)
            if spec.is_zip
            else validate_mto_bytes(data, spec)
            if spec.key == "security_deliverable"
            else validate_csv_bytes(data, spec)
        )
        last_diagnostic = validation.diagnostic
        last_response_meta = {
            "http_status": response.status_code,
            "content_type": response.headers.get("Content-Type", ""),
            "content_length": len(data),
        }
        if not validation.ok:
            last_error = f"{url} -> validation: {validation.errors}"
            log.warning("%s: validation failed: %s", spec.key, validation.errors)
            continue

        raw_dir.mkdir(parents=True, exist_ok=True)
        suffix = ".zip" if spec.is_zip else (".dat" if spec.key == "security_deliverable" else ".csv")
        filename = f"{spec.key}_{trade_date.strftime('%Y%m%d')}{suffix}"
        path = raw_dir / filename
        path.write_bytes(data)
        log.info(
            "%s: OK (%d bytes, %d rows) <- %s",
            spec.key, len(data), validation.rows, url,
        )
        return {
            "key": spec.key, "ok": True, "file": str(path), "url": url,
            "rows": validation.rows, "header": validation.header,
            "member": validation.member_name, "errors": [],
            "diagnostic": validation.diagnostic, "response": last_response_meta,
        }

    return {
        "key": spec.key, "ok": False, "url": last_url,
        "errors": [last_error or "no URL templates configured"],
        "diagnostic": last_diagnostic, "response": last_response_meta,
    }


def _write_json(path: Path, payload) -> None:
    path.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + chr(10), encoding="utf-8")


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description="Download and validate the five Stage 1 NSE EOD sources.")
    parser.add_argument("--out-dir", default="out")
    parser.add_argument("--date", default="", help="Target trading date YYYY-MM-DD (default: current India date)")
    args = parser.parse_args(argv)

    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    for stale in (out_dir / "FAILED", out_dir / ".resolved_date"):
        if stale.exists():
            stale.unlink()

    try:
        target = date.fromisoformat(args.date) if args.date else datetime.now(ZoneInfo("Asia/Kolkata")).date()
    except ValueError as exc:
        parser.error(str(exc))

    dates = candidate_dates(target)
    results_by_date = {}
    session = requests.Session()
    session.headers.update({
        "User-Agent": "NiftySellerFootprint/1.0 (+Stage 1 EOD data collection)",
        "Accept": "text/csv, application/zip, application/octet-stream, */*",
        "Referer": "https://www.nseindia.com/",
    })

    try:
        with tempfile.TemporaryDirectory(prefix=".nse-stage1-", dir=out_dir) as temp_dir:
            work_root = Path(temp_dir)
            chosen = None
            for trade_date in dates:
                log.info("Attempting common trade date %s", trade_date.isoformat())
                raw_dir = work_root / trade_date.strftime("%Y%m%d")
                results = [download_one(session, spec, trade_date, raw_dir) for spec in SOURCES]
                results_by_date[trade_date] = results
                if all(result["ok"] for result in results):
                    chosen = trade_date
                    break
                missing = [result["key"] for result in results if not result["ok"]]
                log.warning("Trade date %s incomplete; missing %s", trade_date.isoformat(), missing)

            if chosen is None:
                failure = {
                    "ok": False,
                    "attempted_dates": [item.isoformat() for item in dates],
                    "per_date": {
                        item.isoformat(): [
                            {key: result.get(key) for key in ("key", "ok", "url", "errors", "diagnostic", "response")}
                            for result in results
                        ]
                        for item, results in results_by_date.items()
                    },
                }
                _write_json(out_dir / "validation_summary.json", failure)
                (out_dir / "FAILED").write_text("Stage 1 collection failed; see validation_summary.json" + chr(10), encoding="utf-8")
                log.error("No candidate trading date validated all five sources.")
                return 1

            chosen_results = results_by_date[chosen]
            resolved = chosen.isoformat()
            output_zip = out_dir / f"nifty-seller-footprint-{resolved}.zip"
            packaged = build_daily_zip(resolved, work_root / chosen.strftime("%Y%m%d"), chosen_results, output_zip)
            _write_json(out_dir / "manifest.json", packaged["manifest"])
            _write_json(out_dir / "validation_summary.json", packaged["summary"])
            (out_dir / ".resolved_date").write_text(resolved + chr(10), encoding="utf-8")
            log.info("Packaged %s (%d validated sources)", output_zip, len(chosen_results))
            return 0
    finally:
        session.close()


if __name__ == "__main__":
    sys.exit(main())
