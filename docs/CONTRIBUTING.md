# Contributing to StatsWrap

## Getting Started
1. Fork the repo: `https://github.com/AadityaMukherjee2007/StatsWrap`
2. Clone: `git clone https://github.com/YOUR_USERNAME/StatsWrap`
3. Open in Android Studio (latest stable)
4. Sync Gradle: File → Sync Project with Gradle Files
5. Run: `./gradlew assembleDebug` → install on emulator

## Development Workflow
1. Create a branch: `git checkout -b feature/your-feature-name`
2. Write code following the style guide below
3. Run checks: `./gradlew lintDebug testDebugUnitTest`
4. Commit: `git commit -m "feat: add your feature"`
5. Push: `git push origin feature/your-feature-name`
6. Open a Pull Request

## Style Guide
- **Kotlin**: Follow [Kotlin Style Guide](https://kotlinlang.org/docs/coding-conventions.html)
- **Compose**: One composable per file. Name matches the component (`WrapCard.kt`)
- **Room**: Entities in `data/*.kt`, DAOs in `*Dao.kt`, one file per class
- **ViewModels**: One `StateFlow<UiState>` data class, named `*ViewModel.kt`
- **Strings**: All user-facing text in `res/values/strings.xml` — never hardcode
- **Colors**: All colors in `res/values/colors.xml` — never hardcode hex values in Compose
- **Icons**: Use `Icons.Default.*` from Material Icons — no custom icon assets unless necessary

## Code Review Checklist (before PR)
- [ ] Compiles: `./gradlew compileDebugKotlin`
- [ ] Lint clean: `./gradlew lintDebug`
- [ ] Tests pass: `./gradlew testDebugUnitTest`
- [ ] No new lint warnings
- [ ] Strings added to `strings.xml` (not hardcoded)
- [ ] No `Log.d()` / `Log.e()` in release code
- [ ] Dark theme tested
- [ ] Edge cases handled (empty states, null data)

## Bug Reports
Open an issue with:
1. Android version + device model
2. Steps to reproduce
3. Expected vs actual behavior
4. Logcat output (if safe to share)

## Feature Requests
Open an issue labeled `enhancement`. Include:
1. The problem it solves
2. Who it benefits
3. How it fits the "shareable wrapped cards" vision
