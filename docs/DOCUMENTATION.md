# StatsWrap — Project Documentation

## What is StatsWrap?
A personal metric tracker that turns your daily data into shareable, beautiful "wrapped" cards. The viral loop is the share card itself — Spotify Wrapped model applied to any stat you care about.

## Repository Structure
```
StatsWrap/
├── app/                              # Main Android app module
│   ├── src/main/
│   │   ├── java/com/statswrap/        # All Kotlin source
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/                 # Room + Repository
│   │   │   ├── ui/                   # Compose screens + components
│   │   │   ├── analytics/            # Insights + card generator
│   │   │   ├── share/                # Image export
│   │   │   ├── export/               # JSON import/export
│   │   │   ├── notification/         # Reminder manager
│   │   │   └── di/                   # Hilt modules
│   │   ├── res/                      # Resources (icons, colors, strings)
│   │   │   ├── drawable/             # Vector drawables
│   │   │   ├── mipmap-*/             # Adaptive icons
│   │   │   ├── values/               # English (default)
│   │   │   ├── values-en/            # English
│   │   │   ├── values-es/            # Spanish
│   │   │   ├── values-fr/            # French
│   │   │   ├── values-de/            # German
│   │   │   ├── values-pt/            # Portuguese
│   │   │   ├── values-zh-rCN/        # Simplified Chinese
│   │   │   ├── values-zh-rTW/        # Traditional Chinese
│   │   │   ├── values-night/         # Dark theme
│   │   │   └── xml/                  # Backup, data rules, locales
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── docs/                             # Documentation (this folder)
│   ├── DOCUMENTATION.md              # Project overview
│   ├── TESTING.md                    # Test guide
│   ├── BUG_CHECK.md                  # Security + integrity checklist
│   ├── OPTIMIZATION.md               # Code + APK optimization
│   └── QA_REPORT.md                  # Audit report
├── marketing/                        # Marketing assets
│   └── play-store-listing.md
├── build/                            # Build outputs (auto-generated)
├── gradle/wrapper/                   # Gradle wrapper
├── gradle.properties
├── settings.gradle.kts
├── SPEC.md                           # Product spec + design
└── README.md
```

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 1.9.x |
| UI Framework | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Local DB | Room (SQLite) |
| Navigation | Navigation Compose |
| Async | Kotlin Coroutines + Flow |
| Charts | Custom Compose Canvas (no paid library) |
| Image export | Compose `GraphicsLayer` + `MediaStore` |
| Notifications | `AlarmManager` + `BroadcastReceiver` |
| Auth (optional) | Firebase Auth (free tier: 50k MAU) |
| Cloud (optional) | Firestore (free tier: 1GB) |
| Build | Gradle 8.x + AGP 8.x |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 34 (Android 14) |

## Data Model
- **Category** — type of stat (fitness, sleep, money, etc.) with color, icon, unit
- **LogEntry** — single data point: categoryId, value, timestamp, note
- **DailyWrap** — generated card for a period: categoryId, value, period, tagline
- **UserSettings** — preferences: reminderTime, theme, notifications

## Core Modules

### `data/`
- `Category.kt` — entity + 8 predefined categories
- `LogEntry.kt` — entity for logged values
- `DailyWrap.kt` — generated wrap card metadata
- `UserSettings.kt` — single-row settings
- `*Dao.kt` — Room DAOs with Flow-based queries
- `StatsWrapDatabase.kt` — Room database with pre-populated categories
- `Repository.kt` — single API for all DB operations

### `ui/`
- `MainActivity.kt` — entry point
- `BottomNavigation.kt` — 5-tab bottom nav
- `theme/Color.kt, Theme.kt, Type.kt` — Material 3 theming
- `components/StatCard.kt, WrapCard.kt, CategoryChip.kt, InsightBubble.kt, TrendChart.kt` — reusable UI
- `screens/HomeScreen.kt, LogScreen.kt, CardsScreen.kt, InsightsScreen.kt, SettingsScreen.kt` — 5 main screens
- `*ViewModel.kt` — 5 ViewModels with StateFlow

### `analytics/`
- `InsightsEngine.kt` — rule-based pattern detection
- `CardGenerator.kt` — auto-generates wrap cards
- `StreakCalculator.kt` — consecutive day counting

### `share/`
- `CardShare.kt` — renders Composable to bitmap, saves to MediaStore

### `notification/`
- `ReminderManager.kt` — daily reminder via AlarmManager

### `export/`
- `DataExporter.kt` — JSON export
- `DataImporter.kt` — JSON import

## Key Principles
1. **Local-first:** All data on-device by default. Cloud sync is opt-in.
2. **Free tier:** No paid services used. All functionality works at scale on free tiers.
3. **Modern:** Jetpack Compose, Material 3, dynamic theming.
4. **Testable:** MVVM with reactive Flow, dependency injection, clear separation of concerns.
5. **Maintainable:** ~900 lines of Kotlin, well-organized into modules.
6. **Performant:** Indexed DB queries, lazy loading, no overdraw.
7. **Secure:** No SQL injection (Room parameter binding), no third-party SDKs leaking data.

## Build & Run

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install on connected device
./gradlew installDebug

# Build release APK
./gradlew assembleRelease

# Generate bundle for Play Store
./gradlew bundleRelease
```

## Contributing
- See `docs/CONTRIBUTING.md`
- See `docs/SECURITY.md` for security policy
- See `docs/PRIVACY.md` for data policy

## License
TBD (MIT or Apache 2.0 — decide before public release)
