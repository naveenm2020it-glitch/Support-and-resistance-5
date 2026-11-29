# Limitations — Stage 1 (documented, not hidden)

1. **NSE URL drift.** Five static templates and configured fallbacks are used. If NSE renames a path, the run fails visibly; update the affected source's url_templates in downloader/config.py.
2. **NSE holiday calendar is not modelled.** Weekends are skipped; a weekday holiday or delayed publication may cause the resolver to step back through a bounded set of candidate weekdays.
3. **Date consistency is strict.** A release is refused unless all five sources validate for one common trade date.
4. **MTO validation is structural.** The type-20 record shape is checked, but all business-field semantics are not independently proven.
5. **Android does not fetch NSE.** This is intentional; import is local through the file picker.
6. **No deep semantic validation.** Series codes, expiry validity, symbol/contract consistency and price sanity are deferred.
7. **Mocked Python tests do not prove connectivity.** Live reachability for the tested date is separately evidenced by Actions run 46266722261.
8. **No independent object storage.** Actions artifacts are retained for 30 days; GitHub Releases are repository-bound. S3/R2 mirroring is not implemented.
9. **No retry on Android import.** Import is single-shot; the user must select the ZIP again after a failure.
10. **Single-date collection only.** The historical 22-session collection requirement (17 + 4 + selected EOD session, with any separately approved buffer date) is not implemented by Stage 1.
11. **No Stage 2 analytics.** Seller footprints, CE/PE aggregation, support/resistance zones, positioning shifts and seller-exit risk are not implemented.
12. **No trading functionality.** The project does not submit orders or provide investment advice.

## Verified evidence

- Live five-source collection for 2026-11-26: [Actions run 46266722261](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46266722261). The log shows all five source keys as OK, followed by packaging and successful Release publication.
- Python offline suite: 11 tests passed in the same run.
- Android importer unit tests and debug APK build: [Actions run 46268328251](https://github.com/naveenm2020it-glitch/Support-and-resistance-5/actions/runs/46268328251).

## Legacy repository boundary

The current legacy MarketIntelligence main tree was compared with this repository's tree. No identical Git blob SHA was found across the two current trees. This supports that no byte-for-byte file was copied into the new repository. It does not prove that the legacy repository was unchanged after the original audit because a trusted pre-audit commit SHA was not supplied.

## Data integrity rule

No source may be fabricated, reconstructed, silently substituted or mixed from another date. If a required report is missing or fails validation, the collection must fail visibly and retain diagnostic evidence.
