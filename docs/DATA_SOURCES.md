# NSE Data Sources — Stage 1

The downloader targets the five source categories below. The URL templates and header tokens are copied from the Stage 1 delivery specification. They are configuration assumptions until an actual GitHub Actions run obtains and validates the responses.

| Key | Source | Expected URL pattern | Validation tokens |
|---|---|---|---|
| cm_udiff | CM UDiFF Common Bhavcopy (ZIP) | https://nsearchives.nseindia.com/content/cm/BhavCopy_NSE_CM_0_0_0_{yyyymmdd}_F_0000.csv.zip | TckrSymb, ClsPric, TtlTradgVol |
| fo_udiff | FO UDiFF Common Bhavcopy (ZIP) | https://nsearchives.nseindia.com/content/fo/BhavCopy_NSE_FO_0_0_0_{yyyymmdd}_F_0000.csv.zip | TckrSymb, XpryDt, StrkPric, OptnTp, OpnIntrst |
| participant_oi | F&O Participant-wise Open Interest (CSV) | https://nsearchives.nseindia.com/content/fo/fao_participant_oi_{ddmmyyyy}.csv; fallback: https://nsearchives.nseindia.com/content/fo/faoparticipantwiseopeninterest{ddmmyyyy}.csv | Client Type, Future Index Long |
| full_bhavcopy | Full Bhavcopy / sec_bhavdata_full (CSV) | https://nsearchives.nseindia.com/products/content/sec_bhavdata_full_{ddmmyyyy}.csv | SYMBOL, CLOSE_PRICE, DELIV_QTY, DELIV_PER |
| security_deliverable | Security-wise Deliverable / MTO (DAT) | https://nsearchives.nseindia.com/archives/equities/mto/MTO_{ddmmyyyy}.DAT | SYMBOL, DELIV_QTY |

## Date formatting

- UDiFF ZIP filenames use YYYYMMDD.
- The other three sources use DDMMYYYY.
- Every source in a successful package must resolve to the same candidate trading date.

## Verification status

**Not live-verified at the time this code was prepared.** NSE may change archive paths, filenames, response headers or report formats. The first manual GitHub Actions run is the authoritative integration check. If a URL returns 404 or a non-report response, inspect the exact URL and response status in the Actions log and update only the relevant template in downloader/config.py.

The downloader treats a response as successful only after the configured validation checks pass. It does not substitute a different date for an individual source, fabricate a missing report, or mark an unvalidated response as present.

## Header validation caveat

The configured tokens are literal header checks. They are not a semantic schema validator. In particular, the MTO DAT format must be confirmed against a real current report. If the actual report has preamble rows, a different delimiter or different field labels, update the validator/configuration only after inspecting an official sample; do not weaken validation to make a failed run pass.
