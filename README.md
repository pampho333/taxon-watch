# Taxon Watch

An independent Android app that alerts you when new observations of selected taxa are uploaded to iNaturalist.

**English and Korean · Android 8.0+ · Version 1.7.1**

[한국어 안내](README.ko.md)

## Features

- Watch up to 10 taxa, including families, genera and species. Descendant taxa are included.
- Filter all watched taxa by one country, or watch worldwide.
- Receive one alert per observation, even when it matches multiple watched taxa.
- Choose English, Korean or Follow system under **Settings → Language**.
- Light, dark and system themes with neutral backgrounds and iNaturalist green accents.
- Search saved observations by scientific name, place or observer, and mark records as read.
- Open observations in a compatible iNaturalist app, with a web-link fallback.
- Choose a color for each taxon with a draggable color field, rainbow hue slider, ten presets or HEX input.
- Switch between **Latest first** and **By taxon** in Records.
- Resume a missed check after internet connectivity returns, without repeated offline API requests.
- Background checks every 15 minutes, 30 minutes, 1 hour or 3 hours.

Native Android views, SQLite and JobScheduler. No WebView, separate monitoring server, login, ads or analytics.

## Install and start

1. Download `TaxonWatch-1.7.1.apk` from the release assets and open it on your Android device. Allow installation from the app used to open the APK if Android asks.
2. Existing users: install over the current app. Do not uninstall first if you want to keep records and settings.
3. Open **Taxa → Find and add taxa**, search for a scientific or common name, and tap **Add**. You can remove the initial Theraphosidae selection.
4. Choose **Settings → Country**. Selecting **Worldwide** removes the country restriction.
5. Tap **Settings → Start alerts** and allow notifications. **Test notification** checks whether Android can display an app notification.

For English on a Korean phone, choose **설정 → 언어 / Language → English**. Switch back through **Settings → Language → 한국어**. Follow system uses Korean for a Korean device language and English otherwise. Switching language preserves watched taxa, country, alert settings, theme and observations.

## Alert behavior

Alerts cover observations newly uploaded after monitoring starts. They do not identify a newly described species, the first record at a locality, or an identification change to an older upload. Captive observations and all quality grades are included.

The first 50 recent records per newly added taxon form a silent baseline. Changing country clears the visible list and pending alerts, then loads a new silent baseline. The selected country applies to every watched taxon; multiple simultaneous countries and different countries per taxon are not supported.

Country filtering uses iNaturalist place IDs and country boundaries, not the observer's nationality or matching words in the place name. Records without usable public location information may be absent from country searches.

## Colors and grouping

Open **Taxa → Choose color** beside a watched taxon. Drag across the color field to select saturation and brightness, and use the rainbow slider for hue. The original/selected previews and HEX input stay in sync. **Adjust saturation and brightness** opens native sliders for precise or accessibility-based input. Tap the original preview to restore it; **Save** applies the selection and **Cancel** leaves the saved color unchanged. The chosen color stays on the device and appears alongside the taxon name on matching records in both themes. New taxa receive an unused preset when one is available. Choosing a color does not change filters, unread status or notification history.

**Records → By taxon** groups the latest 80 records by the most specific matching watched taxon, preserving newest-first order inside each group. Overlapping records appear once, with all matching watched taxa labeled. The group preference persists, and search and unread filtering still apply. **Latest first** returns to chronological order.

## Background checks and limits

- Android battery saving, connectivity and background restrictions can delay checks. This is periodic polling, not instant push delivery.
- If a check encounters an offline connection, its last successful cursor is retained and one persisted, network-constrained recovery job waits in Android. Offline waiting makes no API calls. A check that became due while offline also waits for connectivity.
- A restored connection allows one catch-up pass; repeated requests to queue recovery reuse the same job. Successful regular and recovery checks within 30 seconds coalesce. Recovery is not guaranteed to run immediately: Doze, job backoff after an interrupted connection and manufacturer restrictions still apply.
- HTTP/server failures while the network remains usable wait for the normal polling schedule. Large incomplete scans continue on later scheduled checks. No foreground service, frequent connectivity polling or extra monitoring server is used.
- Force-stopping the app pauses scheduled work until you reopen it. Checks are restored after reboot.
- Broad taxa may need several checks to catch up: each pass handles up to six pages of 200 observations per taxon, with an approximately 150-second overall budget. Incomplete scans resume later.
- Requests are paced at least 1.1 seconds apart. Incremental scans overlap by 48 hours; unusually late indexing may still be missed.
- The list shows up to 80 records at a time; search covers the latest 500 associated saved records.
- Source locality text, scientific names, common names and photo credits are not automatically translated. Existing saved common names are retained when the interface language changes.

## Privacy and attribution

Records and preferences stay on the device. The app connects directly to the public iNaturalist API and loads photos from URLs returned by that API. It does not need iNaturalist credentials or phone location permission. Uninstalling removes local data.

Observation data and photographs belong to iNaturalist contributors and retain their original licenses and attribution requirements. Taxon Watch is not an official iNaturalist app and is not endorsed by iNaturalist.

## Build

Requirements: Linux or a compatible shell, JDK 17+, Python 3 for tests, `zip`, Android SDK Platform 35 and Build Tools 35.0.0.

Set these environment variables locally:

| Variable | Purpose |
| --- | --- |
| `ANDROID_SDK_ROOT` | Android SDK directory; `ANDROID_HOME` is also accepted |
| `THERAWATCH_KEYSTORE` | Private signing keystore path; alias `therawatch` |
| `THERAWATCH_STORE_PASSWORD` | Keystore and key password |

```bash
bash build.sh
bash test.sh
```

Output: `build/TaxonWatch-1.7.1.apk`.

Package: `org.traveler.therawatch`. VersionCode: **9**. MinSdk: **26**. TargetSdk: **35**. The project builds with Android SDK tools directly; Gradle and AndroidX are not required.

The original private signing key is not included. A build signed with a different key cannot update the existing signed app in place.

## Validation

- Android resource/Java compilation, D8 and APK v2/v3 signature verification.
- Same signing certificate and package identity as 1.7.0.
- 206 complete English/Korean string pairs with matching format arguments.
- Host tests for language selection/fallback, country labels, country-filtered pagination, stale responses, SQLite migrations, alert policy, color parsing and grouping.
- The production Engine and Scheduler run against deterministic host adapters to check offline waiting, recovery coalescing in both orders, pagination resumption, HTTP failures, pause/restart and cancellation. These adapters do not emulate Android scheduling.

The 1.7.1 UI and background notifications have not been run on a physical Android device or emulator in this build environment. Host tests and a successful build do not replace device testing.

See [CHANGELOG.md](CHANGELOG.md) for release history.

## Primary references

- [iNaturalist API](https://api.inaturalist.org/v1/docs/)
- [iNaturalist API recommended practices](https://www.inaturalist.org/pages/api+recommended+practices)
- [Android localization](https://developer.android.com/guide/topics/resources/localization)
- [Android JobScheduler](https://developer.android.com/reference/android/app/job/JobScheduler)
