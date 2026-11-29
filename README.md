# NIFTY Seller Footprint Research

Stage 1 foundation for collecting, validating, packaging and locally importing official NSE end-of-day reports.

## Stage 1 scope

- Download five configured NSE report sources for one common trading date.
- Retry transient network and server failures; do not retry permanent HTTP errors.
- Reject HTML error pages, corrupt ZIP files, missing CSV header tokens and empty datasets.
- Package validated original source files with SHA-256 checksums, a manifest and a validation summary.
- Run from GitHub Actions on weekdays or manually for a supplied date.
- Import a daily package ZIP into the Android app for an integrity and file-content preview.

This repository intentionally does not implement seller-footprint calculations, support/resistance derivation, predictions, or other Stage 2/3 analysis. It does not place trades or provide investment advice.

## Repository layout

~~~text
.
├── README.md
├── LICENSE
├── .gitignore
├── requirements.txt
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATA_SOURCES.md
│   ├── STAGE1.md
│   └── LIMITATIONS.md
├── downloader/
│   ├── __init__.py
│   ├── config.py
│   ├── retry.py
│   ├── validation.py
│   ├── packaging.py
│   └── nse_downloader.py
├── tests/
│   ├── __init__.py
│   ├── test_validation.py
│   ├── test_packaging.py
│   └── test_downloader_flow.py
├── .github/
│   └── workflows/
│       └── nse-stage1.yml
└── android/
    ├── settings.gradle.kts
    ├── build.gradle.kts
    ├── gradle.properties
    └── app/
        ├── build.gradle.kts
        └── src/main/
            ├── AndroidManifest.xml
            ├── res/values/strings.xml
            ├── res/values/themes.xml
            └── java/com/niftyseller/footprint/
                ├── MainActivity.kt
                └── importer/
                    ├── ZipImporter.kt
                    └── ImportModels.kt
~~~

## Run the downloader locally

Python 3.11 or later is recommended.

~~~bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
python -m downloader.nse_downloader
~~~

To request a particular date (the downloader may step back over earlier weekdays until it finds one date for which every source validates):

~~~bash
python -m downloader.nse_downloader --date 2026-11-27 --out-dir out
~~~

Run the offline test suite:

~~~bash
pytest -q
~~~

A successful run writes a dated ZIP, manifest, validation summary and resolved-date marker under out/. An unsuccessful run writes FAILED and a diagnostic validation_summary.json. Incomplete source files are kept in a temporary working directory and are not included in the published output.

## GitHub Actions

Open Actions and run “NSE Stage 1 Downloader”, optionally supplying target_date as YYYY-MM-DD. The workflow also runs at 20:00 India Standard Time, Monday to Friday. Successful collection publishes a date-tagged GitHub Release; every run uploads a 30-day diagnostic artifact.

The first live workflow run is the verification gate for the five configured NSE URL patterns. These patterns were not verified against live NSE from the environment used to prepare the Stage 1 source document. See docs/DATA_SOURCES.md.

## Android import

Build the Android project from the android/ directory in Android Studio, then install the app. Download the validated daily ZIP from the GitHub Release and select it using Import ZIP. The app reads the package locally; it does not connect to NSE or GitHub.

## Data integrity and use

Only original responses from the configured NSE URLs are packaged. The downloader does not synthesize rows, replace missing fields, merge dates, or silently mark failed sources as successful. SHA-256 values identify the exact downloaded bytes.

The Stage 1 validators check transport/file integrity, CSV headers and non-empty row counts. They do not prove that every row is semantically correct or that the report is the right report for a trading strategy. Review the manifest and validation summary before using any downloaded data.

This software is a data-collection and file-inspection foundation, not a recommendation to buy or sell securities. Market data may be delayed, corrected, unavailable or subject to exchange terms.
