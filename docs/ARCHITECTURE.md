# Stage 1 Architecture

## Goal
Collect the five configured NSE end-of-day source files for one trading date, validate each response, create one traceable daily ZIP, and make that ZIP inspectable in the Android app.

## Data flow
1. The GitHub Actions runner starts the Python downloader. A local invocation follows the same entry point.
2. The date resolver builds a descending list of weekday candidates. Stage 1 does not contain an NSE holiday calendar.
3. For each candidate date, the orchestrator visits every SourceSpec in downloader/config.py.
4. downloader/retry.py performs HTTP GET with bounded retry/backoff for transient network, 429 and 5xx failures. Permanent HTTP errors such as 404 are surfaced without retrying.
5. downloader/validation.py checks payload type, ZIP integrity where applicable, expected CSV header tokens, minimum data-row count and the observed MTO type-20 record shape.
6. The first date for which all five sources validate is selected. Files from other candidate dates are temporary only.
7. downloader/packaging.py creates a dated ZIP containing original validated responses, manifest.json and validation_summary.json. Each original response is recorded with a SHA-256 digest.
8. GitHub Actions uploads a diagnostic artifact for every run. It publishes a GitHub Release only when the downloader exits successfully.
9. The Android app imports a user-selected ZIP without extracting its contents to shared storage. It requires manifest.json and a successful validation_summary.json, then compares each successful source's calculated SHA-256 with the digest in the manifest. It displays archive entries and CSV previews.
10. The Android Build workflow runs importer unit tests and assembles a debug APK on pushes affecting android/ and on manual dispatch.

## Components
- config.py is the single source registry for source names, URL templates, validation tokens, ZIP flags and minimum rows.
- retry.py isolates HTTP retry behavior.
- validation.py owns ZIP/CSV and payload validation.
- packaging.py owns the durable daily archive and metadata.
- nse_downloader.py owns CLI arguments, date resolution, source orchestration and exit status.
- tests/ use synthetic fixtures and mocked HTTP responses. Tests do not contact NSE.
- android/ is a local ZIP inspector only. It intentionally has no NSE downloader or background sync.

## Release gate
All five sources must validate for the same selected date. A partial or mixed-date collection never produces a successful daily package or Release. The run must fail visibly with the attempted dates and source errors.

## Stage boundary
No option-chain interpretation, seller-position scoring, support/resistance zones, prediction or trading signal is implemented in Stage 1. Those are later stages and require separately specified acceptance criteria and verified input data.

## Verification references
- Live five-source collection for 2026-11-26: https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261
- Python offline tests (11 passed): https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266667632
- Android importer unit tests and debug APK build: https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251 (passed).
