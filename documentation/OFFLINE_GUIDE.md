# Life Garden — Offline-First Guide

- **Zero Network Permissions:** `AndroidManifest.xml` does not request `INTERNET` or cloud account permissions.
- **Local Room Database:** All goals, milestones, tasks, habits, habit logs, journal entries, focus sessions, completion records, achievements, and garden snapshots are stored locally in `life_garden.db`.
- **Local Preferences:** Language, calendar format, theme, graphics profile, reduced motion, season/climate, and sound mixer preferences are stored locally in Jetpack DataStore (`life_garden_prefs`).
- **Backup & Restore:** Use **Settings → Backup JSON / Restore JSON / Export CSV** via Android's Storage Access Framework (`CreateDocument` / `OpenDocument`) without broad storage permissions.
