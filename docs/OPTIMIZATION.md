# StatsWrap — Optimization & Compact Code Guide

## Goal
Keep APK download size < 15MB, code clean, and runtime efficient (launch < 1.5s, no dropped frames).

## APK Size Optimization

### 1. ProGuard / R8 (Minify)
In `app/build.gradle.kts`:
```kotlin
buildTypes {
    getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        isTestCoverageEnabled = false
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
    getByName("debug") {
        isMinifyEnabled = false // faster debug builds
        isShrinkResources = false
    }
}
```

### 2. ProGuard Rules (`app/proguard-rules.pro`)
```
# Room
-keep class com.statswrap.data.** { *; }
-keepattributes *Annotation*

# Kotlin (Reflection used by Hilt and Compose preview)
-keepclassmembers class **.* {
    @androidx.compose.runtime.** <fields>;
    @androidx.compose.runtime.** <methods>;
}

# Keep Compose runtime classes
-keep class androidx.compose.** { *; }
-keep class androidx.compose.material3.** { *; }
-keep class androidx.compose.animation.** { *; }
-keep class androidx.compose.runtime.** { *; }

# Hilt / Dagger
-keepclassmembers,allowobfuscation interface *
-keepclassmembers @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keepclassmembers @dagger.Module interface * { <methods>; <fields>; }
```

### 3. Resource Optimization
- Remove unused resources before release: `./gradlew shrinkReleaseResources`
- Use vector drawables instead of PNG (already done with `ic_launcher_foreground.xml`)
- Compress images for marketing assets (use WebP, < 500KB each)
- Limit asset directories: only `drawable`, `mipmap`, `values`, `values-en`, `values-es`, etc.

### 4. Dependency Optimization
- Remove any unused dependency from `build.gradle.kts`
- Use only `material3:material3` for Compose UI (no Material 2 mixed in)
- Do not include `firebase-analytics` unless tracking share events
- Do not include `coil` unless loading external images (local-only = safe without)
- Use `kotlinx-serialization` (already included) — lighter than Gson for JSON export

### 5. APK Size Check
```bash
# Check APK size
ls -lh app/build/outputs/apk/release/app-release.apk
# Or check AAR / module contributions
./gradlew buildEnvironment
# Check APK Analyzer (Android Studio): Build > Analyze APK
```

## Code Compactness

### 1. Compose Component Patterns
Keep components small and focused. Example for `WrapCard`:
```kotlin
@Composable
fun WrapCard(stat: DataStat, category: Category, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth(), elevation = 4.dp) {
        GradientBackground()
        Column(padding = 16.dp) {
            Text(category.name, style = MaterialTheme.typography.titleLarge)
            AnimatedNumber(stat.value)
            Text(stat.tagline, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
```
No duplication. No unnecessary state. One source of truth.

### 2. ViewModel Patterns
Use `StateFlow` with one `uiState` data class:
```kotlin
data class HomeUiState(
    val isLoading: Boolean = false,
    val categories: List<Category> = emptyList(),
    val stats: Map<String, Double?> = emptyMap(),
    val error: String? = null
)
```
One object holds everything — less boilerplate.

### 3. Repository Pattern (Already Applied)
- One `Repository` class, all DAO access through it
- No direct DAO access from ViewModels
- `Flow` for reactive queries, `suspend` for writes

### 4. Navigation
Use single `NavHostController`. No nested navigation graphs unless needed.

### 5. Image Export (Share)
Use `GraphicsLayer` + `toBitmap()` — no external libraries. Already defined in the spec.

## Runtime Performance

### 1. Launch Time (< 1.5s)
- Lazy initialization: load categories only when needed (Room `onCreate` pre-populates)
- Use `LazyVerticalGrid` (not `Column` with all items) for category list
- `remember` and `derivedStateOf` to avoid unnecessary recomposition
- `Modifier.fillMaxSize()` only where needed — avoid overdraw

### 2. Frame Rate (60fps)
- Avoid heavy calculations inside `@Composable` functions — move to `ViewModel` or `remember`
- Use `LaunchedEffect` for one-time actions, not `remember`
- Use `SideEffect` for analytics/events
- Animate with `spring` specs (not `tween` with long durations for small changes)

### 3. Memory
- No `Bitmap` leaks: use `GraphicsLayer` (managed by Compose) instead of manual `Bitmap` allocations
- Check with `LeakCanary` in debug builds (optional dependency)
- No static references to `Activity` or `Context`

### 4. Database Queries
- Index on `categoryId`, `timestamp` (done in `LogEntry` entity)
- Aggregate queries (AVG, SUM) done in SQL (`Repository` uses Room queries) — faster than Kotlin calculations
- Query limits: use `LIMIT 50` for recent logs to avoid loading all data at once

### 5. Notification / Alarm
- `AlarmManager` (not `WorkManager` for daily reminders) — lower overhead, faster
- `BroadcastReceiver` registered in manifest (not dynamically registered — avoids leak risk)

## Build Optimization Commands

```bash
# Build release APK with minify
./gradlew assembleRelease

# Check APK size
ls -lh app/build/outputs/apk/release/app-release.apk

# Check APK contents
unzip -l app-release.apk | head -30

# Profile with Android Studio
# Tools > Profiler > Memory / CPU / Energy

# Check build time
./gradlew clean assembleRelease --profile > build-profile.html
```

## Metrics to Monitor
- APK download size: target < 15MB (should be ~5-8MB with Compose + Room)
- Launch time: < 1.5s cold start
- Memory usage: < 80MB at rest
- Frame drops: 0 within 3 seconds of user interaction
- Build time: < 60s on clean build
- Code lines: keep under 3000 lines for maintainability (currently ~900 lines)
