# Minimalist Detox Launcher (v4)

An AMOLED-black Android minimalist launcher built with Kotlin and Jetpack Compose, featuring:
- **Launch-Time Permission Prompts**: Requests `READ_CALENDAR` via system dialog and prompts for **Usage Access** on first launch so Screen Time works immediately.
- **Accurate Daily Screen Time**: Uses Android `UsageEvents` (`queryEvents`) from local midnight to now, with automatic fallback to `queryAndAggregateUsageStats`, and refreshes on resume.
- **Live Away Timer**: Tracks real screen-off time using a system `ACTION_SCREEN_OFF` / `ACTION_SCREEN_ON` broadcast receiver (persisted across sessions) and displays both your last offline streak and total screen-off time today.
- **Home Screen**: Clock & date header, Daily Screen Time card, Away Timer card, customizable 8-item pinned favorites list, and a right-edge Niagara-style A–Z app scrubber.
- **Tasks & Calendar Screens**: `TODAY'S PLAN` / `INBOX` tasks and monthly AMOLED calendar with local events + device calendar sync.

## How to Update Your Existing GitHub Repo
Replace these 6 files in your repository (or upload the extracted `app` folder):
1. `app/build.gradle.kts` *(version `1.3.0`)*
2. `app/src/main/java/com/detox/launcher/data/UsageStatsHelper.kt`
3. `app/src/main/java/com/detox/launcher/viewmodel/LauncherViewModel.kt`
4. `app/src/main/java/com/detox/launcher/ui/HomeScreen.kt`
5. `app/src/main/java/com/detox/launcher/ui/AppNavigation.kt`
6. `app/src/main/java/com/detox/launcher/MainActivity.kt`
