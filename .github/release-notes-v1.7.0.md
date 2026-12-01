## Changes

- **Connection recovery:** interrupted offline scans keep their last successful cursor. One Android-managed job waits for connectivity and resumes the missed check. No repeated offline API requests or foreground service.
- **Taxon colors:** open **Taxa → Choose color**. Pick from ten swatches or enter a custom HEX color. Colors persist and work in light and dark themes.
- **Grouped records:** choose **Records → By taxon** or **Latest first**. Overlapping records appear once, under the most specific watched taxon, with all matching taxon labels.
- English and Korean remain supported. Existing countries, watched taxa, records and notification preferences are preserved.

## Install

Download **TaxonWatch-1.7.0.apk** below and install over the existing app. Do not uninstall first. This release uses the same package and signing certificate as 1.6.0. Android 8.0 or newer is required.

## 한국어

- 인터넷이 끊기면 마지막 성공 지점을 보존하고, 연결 복구 후 놓친 조회를 이어갑니다. 오프라인에서 API를 반복 호출하지 않습니다.
- **분류군 → 색상 선택**에서 기본 색상 또는 HEX 색상 코드를 선택합니다.
- **기록 → 분류군별 / 최신순**으로 보기를 전환할 수 있습니다.
- 기존 앱을 삭제하지 않고 APK를 설치하면 기록과 설정을 유지합니다.

## Validation and limits

Resource/Java compilation, D8, APK v2/v3 signatures, signing-certificate continuity, 197 English/Korean string pairs, SQLite migration and host regression tests passed. Deterministic host adapters exercise the production Engine and Scheduler, including offline waiting, both recovery/regular ordering cases, pagination resumption, HTTP errors, pause/restart and cancellation.

This build has not been run on a physical Android device or emulator. Android Doze, job backoff after connection interruption and manufacturer restrictions can still delay recovery and notifications; reconnecting does not guarantee instant delivery. HTTP errors with usable connectivity wait for the normal schedule. Broad taxa may take multiple scheduled passes to catch up.

Assets: signed APK, source ZIP without private signing material, and SHA256SUMS.txt.
