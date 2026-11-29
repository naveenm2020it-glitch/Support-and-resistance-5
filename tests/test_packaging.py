import json
import zipfile
from pathlib import Path

from downloader.packaging import build_daily_zip


def test_build_daily_zip_contains_original_and_metadata(tmp_path: Path):
    source = tmp_path / "participant_oi_20260102.csv"
    source.write_text("Client Type,Future Index Long\nFII,100\n", encoding="utf-8")
    results = [{
        "key": "participant_oi",
        "ok": True,
        "file": str(source),
        "url": "https://example.invalid/report.csv",
        "rows": 1,
        "header": "Client Type,Future Index Long",
        "member": "",
        "errors": [],
    }]

    output = tmp_path / "nse-stage1.zip"
    built = build_daily_zip("2026-01-02", tmp_path, results, output)

    assert output.is_file()
    assert built["summary"]["ok"] is True
    with zipfile.ZipFile(output) as archive:
        names = archive.namelist()
        assert "manifest.json" in names
        assert "validation_summary.json" in names
        assert "raw/participant_oi_20260102.csv" in names
        manifest = json.loads(archive.read("manifest.json"))
        assert manifest["sources"][0]["sha256"]
        assert manifest["sources"][0]["size"] == source.stat().st_size
