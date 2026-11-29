# Stage 1 NSE data sources

Five sources are configured in downloader/config.py. A successful collection requires all five sources to pass validation for one common trade date.

| # | Key | Category | Expected format | Validation |
|---|---|---|---|---|
| 1 | cm_udiff | Cash | ZIP → CSV | ZIP magic + integrity + UDiFF header tokens + data rows |
| 2 | fo_udiff | F&O | ZIP → CSV | ZIP integrity + option-chain field tokens + data rows |
| 3 | participant_oi | Positioning | CSV | Participant OI header tokens + data rows |
| 4 | full_bhavcopy | Price/delivery | CSV | Full bhavcopy header tokens + data rows |
| 5 | security_deliverable | Delivery (MTO) | DAT | NSE type-20 record structure + data rows |

## Official URL templates currently configured

| Key | URL template |
|---|---|
| cm_udiff | https://nsearchives.nseindia.com/content/cm/BhavCopy_NSE_CM_0_0_0_{yyyymmdd}_F_0000.csv.zip |
| fo_udiff | https://nsearchives.nseindia.com/content/fo/BhavCopy_NSE_FO_0_0_0_{yyyymmdd}_F_0000.csv.zip |
| participant_oi | https://nsearchives.nseindia.com/content/fo/fao_participant_oi_{ddmmyyyy}.csv (primary); https://nsearchives.nseindia.com/content/fo/faoparticipantwiseopeninterest{ddmmyyyy}.csv (fallback); https://archives.nseindia.com/content/nsccl/fao_participant_oi_{ddmmyyyy}.csv (fallback) |
| full_bhavcopy | https://nsearchives.nseindia.com/products/content/sec_bhavdata_full_{ddmmyyyy}.csv |
| security_deliverable | https://nsearchives.nseindia.com/archives/equities/mto/MTO_{ddmmyyyy}.DAT |

## Date formatting

- UDiFF ZIP filenames use YYYYMMDD.
- Participant OI, full bhavcopy and MTO use DDMMYYYY.
- Every source in a successful package must resolve to the same candidate trading date.

## Validation notes

- Participant-wise OI uses the PDF-specified NSE FO archive URL first, followed by the documented NSE FO alternate filename and the previously configured NSCCL archive path.
- MTO is a record-oriented DAT report, not a CSV with a conventional SYMBOL/DELIV_QTY header. The validator checks the observed type-20 data-record structure and rejects metadata-only files and HTML error pages.
- The validators check configured header tokens, minimum data-row count, ZIP integrity and payload type. They do not validate every business field or every exchange rule.

## Live verification

GitHub Actions run [46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261) ran for target trade date 2026-11-26. The workflow log reports all five configured sources as OK for that same date:

- cm_udiff: 3,729 rows
- fo_udiff: 34,574 rows
- participant_oi: 5 rows
- full_bhavcopy: 3,571 rows
- security_deliverable: 3,516 rows

The run packaged the five validated sources and published Release nse-stage1-2026-11-26 with the daily ZIP, manifest.json and validation_summary.json.

## If a URL drifts

NSE may rename archive paths. Edit only the affected source's url_templates (or add a fallback template) in downloader/config.py. The orchestrator tries configured templates in order and fails visibly if none succeeds. Never fabricate a response or substitute another date for an individual source.

## Known gaps

- NSE holiday calendar is not modelled; the resolver skips weekends and checks a bounded set of candidate weekdays.
- Deep semantic validation (series codes, expiry validity, symbol/contract consistency and price sanity) is not yet implemented.
- Live catalogue-page discovery is not implemented; Stage 1 uses static URL templates and configured fallbacks.

Sources:
- [NSE F&O reports listing](https://www.nseindia.in/all-reports-derivatives)
- [NSE Capital Markets Post Trade Data technical specification](https://archives.nseindia.com/content/press/EOD_CM.pdf)
