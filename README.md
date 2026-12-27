# Ilham — إلهام

Android (Jetpack Compose) Islamic companion app: prayer times & adhan,
Quran reading/listening, Tasmee (speech-recognition recitation practice),
adhkar, hadith, prayer guide, Qibla, and smart challenges.

## Requirements

- **Android 10 (API 29) or newer.** `minSdk = 29` in `app/build.gradle.kts` is
  the effective minimum and is mirrored by `<uses-sdk>` in
  `app/src/main/AndroidManifest.xml`. APIs above 29 (exact alarms,
  `POST_NOTIFICATIONS`, `PackageInfoFlags`, foreground-service types) are
  guarded by `Build.VERSION` checks, so no API-30+ runtime requirement exists.
- **Building:** JDK 17 and Gradle 8.9 (same as CI in
  `.github/workflows/build-apk.yml`, which runs unit tests, Android Lint,
  and `assembleDebug`). The repository has no Gradle wrapper committed;
  use the CI workflow or a locally installed Gradle 8.9.

## Adhan scheduling

Alarms are one-shot and re-arm themselves: when `AdhanReceiver` fires it
schedules the next upcoming occurrence (today if still future, otherwise
tomorrow) independently of whether the adhan service starts successfully.
Alarms are also (re)scheduled on every app launch, on boot/time/timezone
change (`BootReceiver`), and whenever prayer settings (city, method, Hanafi
Asr, minute offset) change. Alarms armed before the prayer-key extra existed
are resolved by Arabic prayer name so their chain is restored after update.
On Android 12+, exact alarms require the user to grant
`SCHEDULE_EXACT_ALARM`; Settings shows a warning with a shortcut to the
system settings when the permission is missing, instead of silently
degrading to inexact alarms.

## Offline behavior

- **Quran text: works offline.** The full Arabic text (114 surahs, 6,236
  ayahs) is bundled in `app/src/main/assets/quran/ar/` — copied from the
  vendored dataset in `sources/downloaded/fiqh/islamic-library-data`
  (completeness verified programmatically against `QuranCatalog`; upstream
  README states the Islamic texts are public-domain classical texts).
  Downloaded surahs from the AlQuran Cloud API are additionally cached in
  app storage (`quran_cache/`) via atomic temp-file writes and survive
  restarts; corrupt caches are discarded and refetched.
- **Quran audio: requires internet.** Recitation streams from the
  Islamic Network CDN and is not downloaded for offline playback.
- **Adhan audio: cached after first download** (per selected voice), then
  playable offline.
- **Tasmee:** depends on the device's speech recognizer availability and
  may require network access depending on the device/Google services.
  The Tasmee score only matches the recognized transcript against the
  Quran text; it does not assess Tajweed or articulation and does not
  guarantee recitation accuracy.
- Not bundled: the KFGQPC dataset and other vendored material under
  `sources/` are **not** shipped in the app because their licensing could
  not be verified from the vendored copies (no license file).

## Tests

JVM unit tests live in `app/src/test/` (Tasmee matching, prayer-time
calculation, Qibla/catalog invariants) and run in CI via
`gradle testDebugUnitTest`. Android Lint runs in CI as a non-blocking step
(report uploaded as a workflow artifact).
