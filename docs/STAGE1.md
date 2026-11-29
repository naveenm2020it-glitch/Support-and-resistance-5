# Stage 1 Scope and Acceptance Criteria

## In scope
- A configurable registry for five NSE EOD report sources.
- Date-formatted official NSE URL templates with fallback templates where specified.
- Bounded retry/backoff for transient failures and support for Retry-After.
- Detection of HTML error payloads, ZIP integrity checks, expected CSV header-token checks, minimum row-count checks and the observed seven-field MTO type-20 record structure.
- One daily ZIP for one date, with original source responses, manifest, validation summary and SHA-256 digests.
- GitHub Actions manual dispatch and weekday schedule.
- 30-day workflow artifact retention and a GitHub Release on complete success only.
- Android local ZIP import, manifest SHA-256 verification and CSV header/row preview.
- Offline Python unit tests and Android importer unit tests.

## Acceptance criteria
1. Each source is fetched for the same candidate date.
2. A source is accepted only when its payload and configured header/row checks pass.
3. The downloader may step back through earlier weekdays when a date is incomplete. It must never mix source files from different dates into one package.
4. If no candidate date has all five valid sources, the process exits non-zero and writes FAILED plus a diagnostic validation_summary.json.
5. A successful output ZIP contains the original validated source responses, manifest.json and validation_summary.json.
6. The manifest includes source URL, validation status, row count, header preview, original filename, file size and SHA-256 where a file was accepted.
7. GitHub Actions uploads logs/diagnostics for both successful and failed runs.
8. A GitHub Release is created or updated only after a successful complete collection.
9. Android import rejects an empty/invalid ZIP, missing manifest/summary, unsuccessful summary, missing source files and SHA-256 mismatches.
10. Android import displays archive entries, calculated SHA-256 hashes and available CSV header/row previews.
11. The Android CI workflow runs importer unit tests and builds a debug APK. The first successful CI run is required before Android build acceptance is marked complete.
12. The Android app does not fetch data from NSE.

## Verification evidence
- Live Stage 1 run for 2026-11-26: [GitHub Actions run 46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261) — successful, all five configured sources passed the implemented checks.
- Python offline tests: [GitHub Actions run 46266667632](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266667632) — 11 tests passed.
- Android importer unit tests, debug APK build and artifact upload: [GitHub Actions run 46268328251](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251) — build and tests passed; APK artifact uploaded.

## Explicit exclusions
No 22-session historical batch, 17+4+1 session analysis, options-chain interpretation, CE/PE aggregation, seller footprint calculations, support/resistance levels, ML, predictions, broker integration or trade execution are part of this Stage 1 implementation. Those require separate Stage 2/3 requirements.
