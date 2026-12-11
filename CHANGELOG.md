# Changelog

## 1.7.2 — 2026-12-11

- Add persistent collapse/expand for individual taxon groups, Collapse all / Expand all, accessible heading actions and record/unread counts.
- Group the latest 500 saved records before applying a per-group display limit. Show 20 records initially and load more up to 80 per group; retain most-specific grouping for overlaps.
- Deliver already-saved pending alerts when a scan exits through interruption, offline waiting or a coalesced check, without additional API requests. Android scheduling and abrupt process termination can still delay delivery.
- Check GitHub for a newer stable release with an uploaded APK once per day while the app is open. Open its release page automatically once per tag; add manual update checking in Settings. Do not automatically download or install APKs.
- Preserve existing settings, records, colors and signing identity. VersionCode 10; 226 English/Korean resource pairs.
- Add grouping, early notification delivery and release-checker regressions. Build and host tests pass; device UI, browser handoff and background/Doze behavior still require device testing.

## 1.7.1 — 2026-12-02

- Add a native visual color picker: drag the saturation/brightness field and adjust the rainbow hue slider.
- Keep the original/selected previews, presets and HEX input synchronized; retain hue when editing black, white or gray.
- Add expandable native saturation/brightness sliders for precise and accessible selection, plus tap-to-restore original color. Save applies changes; Cancel discards them.
- Preserve existing records, selected colors, settings and connection recovery behavior. VersionCode 9; same signing certificate as 1.7.0.
- Resource/Java/D8 build, signatures and existing host regressions pass. The new touch UI has not been exercised on a device or emulator in this environment.

## 1.7.0 — 2026-12-02

- Keep failed offline scans pending and resume their saved cursor through one persisted, network-constrained Android job. Do not issue offline API retries; HTTP errors with usable connectivity wait for normal polling.
- Coalesce recovery requests and successful checks that overlap within 30 seconds. Track periodic and recovery job cancellation independently.
- Add a persistent per-taxon color picker with ten swatches and custom six-digit HEX colors.
- Add Latest first / By taxon feed modes, matching taxon color labels and deterministic grouping of overlapping records under the most specific watched taxon.
- Preserve existing settings, observations and alert deduplication through database v4 migration; add English/Korean UI strings and regression tests.
- VersionCode 8; same signing certificate as 1.6.0. Device/Doze testing remains necessary.


## 1.6.0 — 2026-10-24

- Add English and Korean resources with Follow system, English and Korean language options.
- Localize notifications, errors, rank labels, country labels and date formats.
- Request taxon/country results in the selected interface language.
- Display previously saved Korean country names in English without resetting monitoring data.
- Preserve themes, watched taxa, country, monitoring preferences and observations across language changes.
- Make country/taxon dialog bodies scrollable for longer translations.
- Add localization and language-resolution tests; provide English and Korean documentation.

## 1.5.0

- Add one country filter shared by all watched taxa, with Worldwide as the default.
- Reset visible memberships and pending alerts on country changes; establish a silent baseline.
- Reject stale responses from previous country selections.

## 1.4.0

- Center bottom navigation labels and icons.
- Use neutral white/dark backgrounds with iNaturalist green accents.
- Open observations in compatible iNaturalist apps before falling back to the web.

## Earlier versions

- Add user-selected taxa, deduplicated alerts, light/dark themes and background scheduling.
- Initial release monitored Theraphosidae.
