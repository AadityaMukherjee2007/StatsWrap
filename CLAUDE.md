# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

StatsWrap is a personal-metric tracker Android app — the "Spotify Wrapped for anything you care about." Users log stats in under 5 seconds and the app auto-generates shareable gradient "wrap cards." **Local-first privacy** is the core promise: all data on-device by default, no ads, no analytics SDK, no premium walls on the free tier. Solo project by Aaditya Mukherjee. App id `com.statswrap` · minSdk 26 · targetSdk 34.

## Tech stack

- **Kotlin 1.9.20** + **AGP 8.2.0** + **Gradle 8.4**
- **Jetpack Compose** (BOM `2024.01.00`) + **Material 3 1.1.x** + `material-icons-extended`
- **Room 2.6.1** (KSP, not kapt) — 4 entities: `Category`, `LogEntry`, `DailyWrap`, `UserSettings`
- **Hilt 2.48** (KSP, not kapt) — `StatsWrapApp : Application` is the entry point
- **Coroutines 1.8.0** + Flow + StateFlow
- **DataStore Preferences 1.0.0** (subscription cache)
- **Firebase BOM 32.7.0** (Auth + Firestore, opt-in via `google-services.json` — not yet present)
- **LemonSqueezy** web checkout via Custom Tabs (Play-Store-ToS friendly, no Google Play Billing)
- **Custom Compose `Canvas`** for line charts (no third-party charting library)

## Build commands

```bash
# Required one-time per shell
export ANDROID_HOME=/home/aadityamukherjee/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64   # or use Java 21 + KSP (already the case)

# Build
./gradlew assembleDebug           # debug APK → app/build/outputs/apk/debug/
./gradlew assembleRelease         # release APK (no proguard-rules.pro yet)
./gradlew bundleRelease           # AAB for Play Store
./gradlew installDebug            # install on connected device
./gradlew compileDebugKotlin      # quick syntax check

# Quality
./gradlew testDebugUnitTest       # JUnit
./gradlew lintDebug               # Android lint
./gradlew shrinkReleaseResources  # strip unused resources
./gradlew clean assembleRelease --profile > build-profile.html
```

`local.properties` is gitignored — each fresh clone must regenerate it (only needs `sdk.dir=...`). `gradle-wrapper.jar` is committed at `gradle/wrapper/`.

## Architecture

**Reactive data flow:** `Room DAO (Flow)` → `Repository (Flow/suspend)` → `ViewModel (StateFlow<UiState>)` → `Composable (collectAsStateWithLifecycle)`.

- `data/` — entities, DAOs (one per file), `StatsWrapDatabase` (singleton via `@Volatile + synchronized`, `fallbackToDestructiveMigration`, seeds 8 default categories + default settings on first `onCreate`), `Repository` (single API for all DB access; ViewModels do NOT touch DAOs directly), `Models.kt` (one immutable `*UiState` per screen with `isLoading`/content/`error`).
- `ui/` — one Composable + one ViewModel per screen. Each ViewModel has a companion `factory(application)` that builds `Repository(StatsWrapDatabase.getInstance(application))` — no Hilt injection at the screen level (Hilt is set up but the manual factory pattern is used).
- `premium/` — `LemonSqueezyConfig` (placeholder variant IDs), `PremiumManager` (opens checkout in Custom Tabs), `SubscriptionRepository` (DataStore-backed), `Subscription` data classes + `FeatureGate` object enforcing FREE-tier limits (5 categories, 10 cards/month, 30-day trend, 3 insights/week, watermark). `StatsWrapApp` is `@HiltAndroidApp` AND implements `PremiumHost`.
- `ui/theme/` — `Color.kt` + `Theme.kt` with dynamic Material 3 colors (Android 12+) and Purple40/Purple80 fallback. Status bar color via `WindowCompat`.

## CRITICAL gotchas

### Build
- **kapt is fundamentally broken on Java 21** (`IllegalAccessError` in `jdk.compiler`). The build already uses **KSP** for both Room and Hilt — do NOT regress to kapt. Easiest fix if you hit module-access errors: switch `JAVA_HOME` to Java 17, or keep Java 21 and rely on the `--add-opens` flags already in `gradle.properties`.
- `app/build.gradle.kts` is the **only** `build.gradle.kts` — there is no root-level one.
- Clean up `settings.gradle.kts.tmp` if it reappears (leftover from an earlier kapt-era attempt).

### Compose / Material 3 (BOM 2024.01.00 = Material3 1.1.x)
- **Use `Divider`, NOT `HorizontalDivider`** (added in Material3 1.2+).
- **No `SegmentedButton`** (1.2+ feature).
- Many composables need `@OptIn(ExperimentalMaterial3Api::class)` for `TopAppBar`.
- Compose compiler is `1.5.4` (matches Kotlin 1.9.20).

### Patterns / rules
- **Repository pattern is enforced** — ViewModels must NOT call DAOs directly. All DB access through `data/Repository.kt`.
- **One `*UiState` data class per screen** (in `data/Models.kt`), one `StateFlow<UiState>` per ViewModel.
- **No hardcoded user-facing strings** in Composables — go in `res/values/strings.xml` and the 7 pre-baked locale folders (`values-en`, `values-es`, `values-fr`, `values-de`, `values-pt`, `values-zh-rCN`, `values-zh-rTW`). Currently `strings.xml` only has `app_name` and `tagline` — large gap.
- **No hardcoded hex colors** in Composables — use `MaterialTheme.colorScheme.*`. (`Category.kt` has ARGB longs in entity data, which is OK.)
- **`fallbackToDestructiveMigration()` is on** — schema changes wipe user data. Add real `Migration` objects before 1.0.
- **No `Log.d/e` of user data** in release. No analytics SDK.

### Premium
- **Free tier is the default** and the app must always work without touching premium. `FeatureGate` enforces limits; never block core flows behind a paywall.
- `StatsWrapApp` MUST implement `PremiumHost` or `rememberSubscriptionStatus()` throws.
- `Subscription.restore()` is a no-op stub returning `false` — real implementation would call your backend.
- `DataStore` name is `"subscription"` — changing it loses cached premium state for existing users.
- LemonSqueezy variant IDs in `LemonSqueezyConfig.kt` are placeholders — must be filled with real IDs before going live.

### Manifest / security
- Permissions: `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION` (location is unused — consider removing).
- Only `MainActivity` has `android:exported="true"`.
- No `google-services.json` — Firebase won't actually init; add before enabling cloud sync.
- `android:supportsRtl="true"` is set — Arabic/Hebrew ready when added.
- No `proguard-rules.pro` yet. No `backup_rules.xml` yet.

## Where things live

```
app/src/main/java/com/statswrap/
├── MainActivity.kt               # 5-tab bottom nav, local var tab state
├── data/                         # entities, DAOs, Database, Repository, UiStates
├── ui/                           # one Screen + one ViewModel per tab
└── premium/                      # LemonSqueezy + DataStore + FeatureGate + StatsWrapApp
```

`docs/` has 9 markdown files: `DOCUMENTATION.md`, `TESTING.md`, `BUG_CHECK.md`, `OPTIMIZATION.md`, `SECURITY.md`, `SECURITY_AUDIT.md`, `PRIVACY.md`, `CONTRIBUTING.md`, `QA_REPORT.md`. `marketing/` has `play-store-listing.md` and `viral-campaign.md`. `SPEC.md` is the 1-page product spec.

## Worktree note

The worktree at `.claude/worktrees/polished-brewing-nautilus/` is a separate working copy on its own branch (`worktree-polished-brewing-nautilus`). For non-trivial edits, work in the worktree (it auto-isolates you from the user's main checkout). For simple reads, the canonical source is `/home/aadityamukherjee/saas/StatsWrap/`.

## License

TBD (MIT or Apache 2.0). Do not add license headers assuming either.
