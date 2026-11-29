# NIFTY Seller Footprint Research

Clean, staged research project for NSE NIFTY option-seller positioning. Stage 1 collects and validates official NSE EOD files; later stages analyse only verified source data.

## Stages

| Stage | Scope | Status |
|---|---|---|
| 1 | Download, validate and package five NSE EOD sources for one common trade date; Android ZIP integrity inspection | Core Python collection, release and Android build verified; release-ZIP-on-device acceptance check remains |
| 2 | Seller-footprint analytics from verified Stage 1 and historical source files | Not started |
| 3 | Walk-forward validation of Stage 2 signals | Not started |

Stage 1 must not be treated as complete until every acceptance criterion in [docs/STAGE1.md](docs/STAGE1.md) is evidenced. Stage 2 must not start before that gate is approved.

## Stage 1 data sources

See [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md). The five configured sources are CM UDiFF Common Bhavcopy, FO UDiFF Common Bhavcopy, Participant-wise OI, Full Bhavcopy and Security-wise Deliverable (MTO). The downloader requires all five to validate for one common trade date.

## How it runs

- **GitHub Actions** runs at 20:00 IST Monday–Friday and supports manual dispatch.
- A successful run packages the five original source files, manifest.json and validation_summary.json into one dated ZIP.
- A diagnostic workflow artifact is uploaded for every run and retained for 30 days.
- A GitHub Release is created or updated only after all five sources pass for the same date. The Release includes the ZIP and both JSON files.
- **Android app** imports a user-selected ZIP locally through the system file picker. It verifies archive/manifest checksums and previews CSV content. It does not fetch NSE data.

## Current verification evidence

- Live five-source collection for 2026-11-26: [Actions run 46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261). All five source logs report OK for the same date; a Release with the ZIP and two JSON assets was published.
- Python offline suite: [Actions run 46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261) — 11 tests passed.
- Android importer unit tests, debug APK build and APK artifact upload: [Android Build run 46268328251](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251) — successful.

The Android CI result proves the project builds and its importer unit tests pass. It does not by itself prove that the published NSE Release ZIP has been imported on a physical Android device and that its displayed entries have been compared with the live Release manifest. That acceptance check remains open.

## Repository layout

~~~text
.
├── .github/workflows/
│   ├── android-build.yml
│   ├── nse-stage1.yml
│   └── python-tests.yml
├── android/
│   ├── app/src/main/java/com/niftyseller/footprint/
│   │   ├── MainActivity.kt
│   │   └── importer/
│   │       ├── ImportModels.kt
│   │       └── ZipImporter.kt
│   ├── app/src/main/res/values/{strings.xml,themes.xml}
│   ├── app/src/test/java/com/niftyseller/footprint/importer/ZipImporterTest.kt
│   ├── app/build.gradle.kts
│   ├── build.gradle.kts
│   ├── gradle.properties
│   └── settings.gradle.kts
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATA_SOURCES.md
│   ├── LIMITATIONS.md
│   ├── MERGE_PROCEDURE.md
│   └── STAGE1.md
├── downloader/
│   ├── __init__.py
│   ├── config.py
│   ├── nse_downloader.py
│   ├── packaging.py
│   ├── retry.py
│   └── validation.py
├── tests/
│   ├── __init__.py
│   ├── test_downloader_flow.py
│   ├── test_packaging.py
│   └── test_validation.py
├── .gitignore
├── LICENSE
├── README.md
└── requirements.txt
~~~

## Local use (optional)

~~~bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
pytest -q
python -m downloader.nse_downloader --out-dir out
~~~

To request a date explicitly, use --date YYYY-MM-DD. The resolver may step back through candidate weekdays until it finds a date for which all five sources validate. It must never combine reports from different dates.

## Data integrity and project boundaries

Only original responses from the configured NSE URLs are packaged. The downloader must not synthesize rows, reconstruct missing reports, substitute fields, mix dates or silently pass failed sources. SHA-256 values identify the downloaded bytes.

Stage 1 validation is structural, not a guarantee that every field is semantically correct. The 22-session historical collection, option-chain analytics, CE/PE aggregation, seller footprints, S1/S2/R1/R2 zones, positioning shifts and seller-exit risk belong to later approved stages; they are not implemented here.

No predictions, trade execution or investment advice are provided. Do not modify the legacy MarketIntelligence repository. See [docs/LIMITATIONS.md](docs/LIMITATIONS.md) and [docs/MERGE_PROCEDURE.md](docs/MERGE_PROCEDURE.md).
