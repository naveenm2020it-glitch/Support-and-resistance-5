"""Build the dated ZIP, manifest and validation summary."""
import hashlib
import json
import zipfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 16), b""):
            digest.update(chunk)
    return digest.hexdigest()


def build_daily_zip(
    trade_date: str,
    work_dir: Path,
    results: List[Dict],
    out_zip: Path,
) -> Dict:
    """Build one same-date package from result records returned by download_one."""
    manifest = {
        "trade_date": trade_date,
        "created_utc": datetime.now(timezone.utc).isoformat(),
        "sources": [],
    }
    summary = {
        "trade_date": trade_date,
        "ok": all(result["ok"] for result in results),
        "missing": [result["key"] for result in results if not result["ok"]],
        "sources": [],
    }

    out_zip.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_zip, "w", zipfile.ZIP_DEFLATED) as archive:
        for result in results:
            entry = {
                "key": result["key"],
                "url": result.get("url", ""),
                "ok": result["ok"],
                "rows": result.get("rows", 0),
                "header": result.get("header", ""),
                "member": result.get("member", ""),
                "errors": result.get("errors", []),
            }
            source_file = result.get("file")
            if source_file and Path(source_file).is_file():
                path = Path(source_file)
                entry["file"] = path.name
                entry["size"] = path.stat().st_size
                entry["sha256"] = sha256_file(path)
                archive.write(path, arcname=f"raw/{path.name}")

            manifest["sources"].append(entry)
            summary["sources"].append({
                key: entry.get(key)
                for key in ("key", "ok", "rows", "member", "errors")
            })

        archive.writestr("manifest.json", json.dumps(manifest, indent=2, ensure_ascii=False))
        archive.writestr("validation_summary.json", json.dumps(summary, indent=2, ensure_ascii=False))

    return {"manifest": manifest, "summary": summary, "zip": str(out_zip)}
