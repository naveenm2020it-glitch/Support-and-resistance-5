# Stage 1 Limitations

- **NSE URL drift:** URL templates are configuration assumptions and have not been live-verified here. The first Actions run is the verification gate.
- **No NSE holiday calendar:** Stage 1 skips weekends only. A weekday holiday or delayed publication may cause the resolver to step back to an earlier weekday, up to the candidate limit.
- **Same-date gate:** Every source must validate for the same candidate date. Mixed-date packages are not allowed.
- **No semantic report validation:** Checks cover payload type, ZIP integrity, required header tokens and row count. They do not validate every field value, contract, expiry, symbol, series or exchange business rule.
- **MTO format uncertainty:** Security-wise Deliverable is treated as a loosely specified CSV-like DAT payload. Its modern delimiter and header format must be confirmed from an official sample.
- **No fabricated data:** Missing sources are not reconstructed, substituted or silently passed.
- **Mocked tests only:** Offline tests validate program logic, not NSE connectivity or current report formats.
- **Android is offline/local:** The app imports a daily ZIP selected by the user. It does not download from NSE or GitHub, and it does not repeat the full NSE semantic validation.
- **No Stage 2 analysis:** No seller footprint, support/resistance, positioning shift or seller-exit risk calculation is implemented.
- **No trading functionality:** This project does not submit orders or provide investment advice.
