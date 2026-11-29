# Stage 1 Scope and Acceptance Criteria

## In scope

- A configurable registry for five NSE EOD report sources.
- Date-formatted official NSE URL templates with fallback templates where specified.
- Bounded retry/backoff for transient failures and support for Retry-After.
- Detection of HTML error payloads, ZIP integrity checks, CSV header-token checks and non-empty row-count checks.
- One daily ZIP for one date, with original source responses, manifest, validation summary and SHA-256 digests.
- GitHub Actions manual dispatch and weekday schedule.
- 30-day workflow artifact retention and a GitHub Release on complete success only.
- Android local ZIP import, entry hashing and CSV preview.
- Offline unit tests with mocked network behavior.

## Acceptance criteria

1. Each source is fetched for the same candidate date.
2. A source is accepted only when its payload and configured header/row checks pass.
3. The downloader may step back through earlier weekdays when a date is incomplete. It must never mix source files from different dates into one package.
4. If no candidate date has all five valid sources, the process exits non-zero and writes FAILED plus a diagnostic validation_summary.json.
5. A successful output ZIP contains the original validated source responses, manifest.json and validation_summary.json.
6. The manifest includes source URL, validation status, row count, header preview, original filename, file size and SHA-256 where a file was accepted.
7. GitHub Actions uploads logs/diagnostics for both successful and failed runs.
8. A GitHub Release is created or updated only after a successful complete collection.
9. Android import displays the archive entries, SHA-256 hashes and available CSV header/row previews.
10. The Android app does not fetch data from NSE.

## Explicit exclusions

No 22-session historical batch, 17+4+1 session analysis, options-chain interpretation, CE/PE aggregation, seller footprint calculations, support/resistance levels, ML, predictions, broker integration or trade execution are part of this Stage 1 implementation. Those require separate Stage 2/3 requirements.

## Verification state

The repository code and tests are part of the Stage 1 delivery. Offline tests must be run in a Python environment, Android compilation must be run with an Android SDK/Gradle environment, and live source verification must be performed by the GitHub Actions runner. Passing mocked tests alone does not verify NSE URL availability.
