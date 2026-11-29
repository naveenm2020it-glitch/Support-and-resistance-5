# NSE Data Sources — Stage 1

The downloader targets five official NSE EOD report categories.

| Key | Source | URL pattern | Validation |
|---|---|---|---|
| cm_udiff | CM UDiFF Common Bhavcopy (ZIP) | https://nsearchives.nseindia.com/content/cm/BhavCopy_NSE_CM_0_0_0_{yyyymmdd}_F_0000.csv.zip | UDiFF CSV header tokens |
| fo_udiff | FO UDiFF Common Bhavcopy (ZIP) | https://nsearchives.nseindia.com/content/fo/BhavCopy_NSE_FO_0_0_0_{yyyymmdd}_F_0000.csv.zip | UDiFF option-chain field tokens |
| participant_oi | F&O Participant-wise Open Interest (CSV) | https://archives.nseindia.com/content/nsccl/fao_participant_oi_{ddmmyyyy}.csv | Participant OI CSV header tokens |
| full_bhavcopy | Full Bhavcopy / sec_bhavdata_full (CSV) | https://nsearchives.nseindia.com/products/content/sec_bhavdata_full_{ddmmyyyy}.csv | Full bhavcopy header tokens |
| security_deliverable | Security-wise Delivery Positions / MTO (DAT) | https://nsearchives.nseindia.com/archives/equities/mto/MTO_{ddmmyyyy}.DAT | NSE type-20 security data records |

## Date formatting

- UDiFF ZIP filenames use YYYYMMDD.
- The other three sources use DDMMYYYY.
- Every source in a successful package must resolve to the same candidate trading date.

## Validation notes

- NSE's F&O reports listing identifies the participant-wise open-interest report as fao_participant_oi_DDMMYYYY.csv. The downloader uses the NSE archives host and nsccl path for this report.
- MTO is a record-oriented DAT report, not a CSV with SYMBOL and DELIV_QTY header columns. NSE's Capital Markets Post Trade Data technical specification describes type-10 metadata/header records and type-20 data records containing record type, serial number, security name, traded quantity, deliverable quantity and delivery percentage.
- The MTO validator now requires type-20 data rows and checks the six-field record structure. It rejects metadata-only files and HTML error pages.

## Verification status

The first live Actions run (2026-11-29) confirmed that CM UDiFF, FO UDiFF and full bhavcopy downloaded and passed validation for 2026-11-26. It also exposed two implementation problems: the participant OI URL used the wrong archive host/path, and MTO was incorrectly validated as a CSV header row.

The participant OI URL and MTO validator have now been corrected. A new Actions run is still required to verify that the corrected sources return the expected content for a common trade date. The repository must not be considered Stage 1 complete until all five sources pass that run.

Sources:
- NSE F&O reports listing: https://www.nseindia.in/all-reports-derivatives
- NSE Capital Markets Post Trade Data technical specification: https://archives.nseindia.com/content/press/EOD_CM.pdf

The downloader does not substitute a different date for an individual source, fabricate a missing report, or mark an unvalidated response as present.
