# Stage 1 Limitations

## Verified in the repository
- **Live collection evidence:** GitHub Actions run [46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261) completed successfully for 2026-11-26 and the workflow reported all five configured sources passing the current Stage 1 checks.
- **Offline Python tests:** the Python test workflow completed successfully with 11 tests in the run recorded at [46266667632](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266667632).
- **MTO parser:** the observed type-20 record shape is validated as seven fields. This is a structural check, not proof that every business field is correct.
- **Android archive integrity:** the importer now requires a non-empty ZIP, manifest.json, a successful validation_summary.json, and a matching SHA-256 for every successful source listed in the manifest. Android CI run [46268328251](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251) completed its importer unit tests, debug APK build and artifact upload successfully. The APK artifact is available for 14 days.

## Remaining limitations
- **NSE URL drift:** the successful run proves the configured URLs worked for 2026-11-26. It does not guarantee future URL stability or availability on every trading day.
- **No NSE holiday calendar:** Stage 1 skips weekends only. A weekday holiday or delayed publication may cause the resolver to step back to an earlier weekday, up to the candidate limit.
- **Same-date gate:** every source must validate for the same candidate date. Mixed-date packages are not allowed.
- **Limited semantic validation:** checks cover payload type, ZIP integrity, configured header tokens, row count and the observed MTO record shape. They do not validate every field value, contract, expiry, symbol, series or exchange business rule.
- **No fabricated data:** missing sources are not reconstructed, substituted or silently passed.
- **Mocked tests:** Python unit tests validate program logic, not NSE connectivity. The successful live run is separate evidence for the selected date only.
- **Android is offline/local:** the app imports a user-selected daily ZIP. It does not download from NSE or GitHub and does not repeat the full NSE semantic validation.
- **Historical batch not implemented:** the 22-session historical collection (17 prior sessions + 4 recent sessions + selected EOD session, plus any separately approved buffer date) is not part of this single-date Stage 1 workflow.
- **No Stage 2 analysis:** seller footprints, support/resistance zones, positioning shifts and seller-exit risk calculations are not implemented.
- **No trading functionality:** this project does not submit orders or provide investment advice.

## Audit boundary
The current legacy MarketIntelligence main head is ba2df1c77ad2e846dc8983b9cd902473a8e53c07 (2026-11-27T22:49:34Z). A recursive comparison of the current trees found no identical Git blob SHA shared between the 2,073 legacy files and the 32 new-project files, including across different paths. This supports that no byte-for-byte file was copied into the new repository. It does not prove the legacy repository was unchanged after the original audit because the trusted pre-audit commit SHA was not supplied; therefore historical zero-change status remains unverified.
