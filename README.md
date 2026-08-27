# StatsWrap

**Your life, beautifully wrapped.**

A personal metric tracker that turns your daily data into shareable, stunning wrap cards — Spotify Wrapped for anything you care about.

## Features
- 8 predefined categories: Fitness, Money, Sleep, Screen Time, Mood, Reading, Water, Steps
- One-tap logging (5 seconds or less)
- Auto-generated beautiful wrap cards with gradient backgrounds
- Trend charts over 7d / 30d / all time
- Smart insights (rule-based, no LLM)
- Streak tracking
- Share to any app via Android share sheet
- Free, forever — no ads, no premium walls
- Local-first privacy (data on your device)
- 7 language translations ready: English, Spanish, French, German, Portuguese, Simplified Chinese, Traditional Chinese

## Tech Stack
- Kotlin 1.9 + Jetpack Compose
- Material 3 design
- Room (local database)
- MVVM + Hilt dependency injection
- $0 free tier only (no paid services)

## Build & Run
```bash
./gradlew assembleDebug      # Build APK
./gradlew installDebug       # Install on connected device
./gradlew testDebugUnitTest  # Run unit tests
./gradlew assembleRelease    # Build release APK
```

## Documentation
- [Product Spec](SPEC.md)
- [Project Overview](docs/DOCUMENTATION.md)
- [Testing Guide](docs/TESTING.md)
- [Bug & Integrity Checklist](docs/BUG_CHECK.md)
- [Optimization Guide](docs/OPTIMIZATION.md)
- [Security Policy](docs/SECURITY.md)
- [Privacy Policy](docs/PRIVACY.md)
- [Contributing](docs/CONTRIBUTING.md)
- [QA Report](docs/QA_REPORT.md)
- [Marketing](marketing/play-store-listing.md)

## Architecture
Clean Architecture + MVVM. Reactive data flow: `Repository` (Flow) → `ViewModel` (StateFlow) → `Composable` (collectAsStateWithLifecycle).

## Monetization (Optional, Future)
- Free tier: 5 categories, 10 cards/month, on-device only
- Premium ($2.99/mo or $19.99/yr): unlimited categories, unlimited cards, custom themes, cloud sync, PDF export
- Team ($4.99/mo): shared leaderboards, group challenges

## License
TBD (to be decided before public release)

## Author
Aaditya Mukherjee
