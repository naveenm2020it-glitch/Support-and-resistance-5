# Architecture — Stage 1

## Goal

Collect the five configured NSE end-of-day source files for one trading date, validate each response, create one traceable daily ZIP, and make that ZIP inspectable in the Android app.

## Data flow

~~~text
NSE archives (5 report URLs)
        |
        | HTTPS from GitHub Actions runner
        v
Python downloader
  config -> retry -> validation -> packaging
        |
        | one dated ZIP + manifest + validation summary
        v
GitHub Release + 30-day Actions artifact
        |
        | user downloads Release ZIP
        v
Android app (Storage Access Framework)
  ZIP validation -> manifest/hash checks -> CSV preview
~~~

## Module responsibilities

| Module | Responsibility | Depends on |
|---|---|---|
| config.SourceSpec | Registry of five sources, URL templates, header tokens, minimum rows and ZIP flags | — |
| retry.fetch_with_retry | HTTP GET with bounded exponential backoff and Retry-After | requests |
| validation | ZIP magic/integrity, HTML/error detection, CSV header-token and row-count checks, MTO record validation | stdlib |
| packaging | Build dated ZIP, manifest (SHA-256 and size) and validation summary | stdlib |
| nse_downloader | Resolve one common trade date, orchestrate downloads and fail visibly | above |
| .github/workflows/nse-stage1.yml | Schedule/manual dispatch, run tests and downloader, upload artifact, gated Release | GitHub Actions |
| Android ZipImporter | Read selected ZIP, verify entries against manifest, preview CSV rows | Android/Kotlin |

## Hard rules enforced in code

1. **Single trade date.** A Release is produced only when all five sources validate for the same trade date. Mixed dates are rejected.
2. **Fail visible.** Failed collection exits non-zero and writes a FAILED marker plus JSON diagnostics; it must never silently pass.
3. **No phone-side NSE calls.** NSE downloads run on the GitHub runner, not the Android app.
4. **No fabricated or substituted data.** Original downloaded bytes are retained; missing reports are not reconstructed or replaced.
5. **Legacy repository isolation.** Do not modify MarketIntelligence; this repository is a separate project.

## Android boundary

The Android application is an offline ZIP inspector. It does not download from NSE or GitHub, and it does not repeat every server-side semantic validation. It checks archive structure, required metadata and SHA-256 values, then displays file and CSV previews.

## Stage 2 boundary

Stage 2 is not implemented. It may add an analytics package that consumes validated daily ZIPs and separately approved historical reports. It must not change the Stage 1 raw files, manifest contract or validation evidence without a reviewed compatibility change.

## Verification references

- Live five-source EOD collection and Release publication: https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261
- Python offline tests: 11 passed in the same run.
- Android importer tests, debug APK build and artifact upload: https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251
