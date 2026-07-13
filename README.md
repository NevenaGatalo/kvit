# Kvit

Android subscription tracker — know when the next charge lands, what you pay per month/year, and get reminded before a renewal so you can cancel in time.

- **Local-first, no account required.** All data stays on-device (Room/SQLite). Onboarding ends with an optional login/register; skipping keeps everything local.
- **Stack:** Kotlin · Jetpack Compose (Material 3) · Room · DataStore · WorkManager · Navigation Compose.
- **Package:** `rs.tapizlabs.kvit`
- **Design:** dark + light, high-contrast rounded UI with a single lime accent (`#DFFF3E`).

## Modules / structure

```
app/src/main/java/rs/tapizlabs/kvit/
  ui/theme/        Compose color/type/theme tokens
  data/            Room entities, DAO, database, DataStore prefs
  feature/
    onboarding/    3-screen intro + optional auth-choice
    dashboard/     subscription list, monthly total, tabs
    editor/        add/edit subscription form
  reminder/        WorkManager daily job + notifications
```

## Build

```bash
./gradlew assembleDebug
```

## Status

MVP scaffold. Login/register are UI stubs (skip → fully local). Backend sync is a phase-2 concern.
