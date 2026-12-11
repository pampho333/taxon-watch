## Taxon Watch 1.7.2

### What changed

- **Collapse taxon groups:** tap a taxon heading in Records → By taxon to collapse or expand its observations. The app remembers your choice. Collapse all / Expand all and record/unread counts make long feeds easier to navigate.
- **More useful grouped feed:** group the latest 500 saved records before limiting each group. Start with 20 records per group and use Show more up to 80. Overlapping observations still appear once under the most specific watched taxon.
- **Pending notification delivery:** deliver observations already saved when a scan is interrupted or exits early, without extra network polling. Android background restrictions and abrupt process termination can still delay notifications.
- **App update checks:** while the app is open, check GitHub at most once daily. A newer stable release with an uploaded APK opens automatically once per release tag. Settings → Check for updates can check immediately and reopen the release. APK download and installation remain manual.

### Install

Download **TaxonWatch-1.7.2.apk** below and install over the current app. Do not uninstall first if you want to retain settings and records. The package and signing certificate are unchanged. Android 8.0+; English and Korean; versionCode 10.

Versions 1.7.1 and earlier need this manual update once to receive future update checks.

### Validation

Signed APK build, signature continuity, 226 matching English/Korean strings, SQLite migrations and host regressions for grouping, pending notifications, network recovery and app update policy. UI, browser navigation and real background/Doze behavior have not been exercised on a physical device or emulator in this build environment.

---

분류군별 목록 접기·펼치기와 상태 저장, 모두 접기·펼치기, 그룹별 더 보기를 추가했습니다. 조회 중단 시 이미 저장된 대기 알림 전달을 개선했으며, 새 버전이 있으면 GitHub 릴리스로 자동 이동합니다. 자동 업데이트 확인은 앱을 열 때 하루 한 번이며 같은 릴리스로 반복 이동하지 않습니다. 설정에서 수동 확인도 가능합니다. APK 설치는 직접 진행합니다.

기존 앱을 삭제하지 않고 APK를 덮어 설치하면 기록과 설정을 유지합니다. 실제 기기의 절전 상태에서 알림이 전달되는 시점은 추가 확인이 필요합니다.
