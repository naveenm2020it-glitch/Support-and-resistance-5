"""Mocked network test: the orchestrator must fail visibly on an invalid source."""
from unittest.mock import patch

import downloader.nse_downloader as downloader


class FakeResponse:
    def __init__(self, content: bytes):
        self.content = content
        self.status_code = 200
        self.headers = {"Content-Type": "text/plain"}


def test_fails_visibly_when_a_source_is_invalid(tmp_path):
    def fake_fetch(session, url, **kwargs):
        if "BhavCopy_NSE_CM" in url:
            return FakeResponse(b"<!DOCTYPE html><html>blocked</html>")
        if "BhavCopy_NSE_FO" in url:
            return FakeResponse(b"not-a-zip")
        if "participant_oi" in url or "faoparticipantwiseopeninterest" in url:
            return FakeResponse(b"Client Type,Future Index Long\nFII,1\n")
        if "sec_bhavdata_full" in url:
            return FakeResponse(b"SYMBOL,CLOSE_PRICE,DELIV_QTY,DELIV_PER\nABC,1,1,1\n")
        if "MTO_" in url:
            return FakeResponse(b"SYMBOL,DELIV_QTY\nABC,1\n")
        raise AssertionError(f"Unexpected URL: {url}")

    output = tmp_path / "out"
    with patch.object(downloader, "fetch_with_retry", side_effect=fake_fetch):
        exit_code = downloader.main([
            "--out-dir", str(output),
            "--date", "2026-01-02",
        ])

    assert exit_code == 1
    assert (output / "FAILED").is_file()
    assert (output / "validation_summary.json").is_file()
    assert not list(output.glob("nifty-seller-footprint-*.zip"))
    assert not list(output.glob(".nse-stage1-*"))
