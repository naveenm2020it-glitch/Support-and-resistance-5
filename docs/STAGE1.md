# Stage 1 — Scope, Acceptance and Gate

## In scope

- Download five official NSE EOD sources from a GitHub Ubuntu runner.
- Validate ZIP integrity, payload type, configured header tokens, minimum data rows and the MTO type-20 record shape.
- Resolve one common trade date on which all five sources validate.
- Package the original source files with manifest.json and validation_summary.json.
- Publish the ZIP as a GitHub Release only after complete success.
- Import a user-selected ZIP locally in Android through the Storage Access Framework; show entries, SHA-256 values and CSV previews.
- Run offline Python tests and Android importer unit tests/build in CI.

## Out of scope

- Seller-footprint analytics and option-chain interpretation.
- CE/PE aggregation, seller-position scoring, support/resistance zones and seller-exit risk.
- Predictions, signals or accuracy claims.
- Live/intraday data or phone-side NSE download.
- Historical 22-session collection (17 prior completed sessions + 4 recent completed sessions + selected EOD session, plus any separately approved buffer date). This is a separate approved collection requirement, not part of the single-date Stage 1 downloader.

## Acceptance criteria — Stage 1 is complete only when every item is evidenced

| # | Acceptance criterion | Current evidence/status |
|---|---|---|
| 1 | New repository contains the complete project tree and support files | Present; current tree also includes Android/Python CI and importer tests |
| 2 | pytest -q passes with zero failures | Passed: 11 tests in Actions run 46266722261 |
| 3 | Live Actions workflow succeeds and logs five <key>: OK lines for one date | Passed: run 46266722261; all five reported OK for 2026-11-26 |
| 4 | Release nse-stage1-YYYY-MM-DD exists with ZIP and both JSON assets | Passed: nse-stage1-2026-11-26 has the ZIP, manifest and validation summary |
| 5 | ZIP contains five raw source files plus manifest and validation summary | Package was produced with five validated sources; archive entry listing has not yet been independently captured as acceptance evidence |
| 6 | Validation summary has ok:true, missing:[], and five successful source entries | Workflow succeeded with all five sources; JSON content should be inspected and attached as explicit evidence before final sign-off |
| 7 | Manifest records one trade date and five source hashes/sizes | Manifest asset is published; its full contents have not yet been independently checked against the ZIP |
| 8 | APK builds, imports the actual Release ZIP and displays entries matching the manifest | APK build and importer unit tests passed in run 46268328251; actual Release ZIP import/device comparison is still pending |
| 9 | Limitations are reviewed against real run | Reviewed and recorded in docs/LIMITATIONS.md |

## Verification evidence

- Live collection: [Actions run 46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261) — all five configured sources passed for 2026-11-26; Release published.
- Python tests: 11 passed in the live workflow run above.
- Android importer tests, debug APK build and artifact upload: [Actions run 46268328251](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251) — successful.

## Gate

Do not begin Stage 2 implementation until all nine acceptance criteria are checked with evidence and the Stage 1 gate is explicitly approved. A green build alone does not satisfy the data-package and on-device import criteria.
