# FlashCards

A flashcard app with spaced repetition (SM-2 style scheduling), local accounts,
per-deck study sessions, progress statistics and daily review reminders.

- Kotlin + Jetpack Compose (Material 3), single-activity with Navigation Compose
- Accounts, decks, cards and review history stored locally per user
- SM-2/Anki-style scheduling: learning steps, ease factor (1.3–3.0),
  Hard repeats the interval, Good grows 1d → 6d → interval × ease,
  Easy adds a bonus, with a late-review boost
- WorkManager-powered daily reminders when cards are due
- Adaptive layouts: bottom navigation bar on phones, navigation rail on larger screens

## Build

```bash
./gradlew :app:assembleDebug   # debug APK
./gradlew :app:assembleRelease # signed release APK (needs keystore.properties)
./gradlew :app:bundleRelease   # Play Store bundle (.aab)
```

Release signing is configured in `app/build.gradle.kts` via a
`keystore.properties` file in the project root (never committed).
