# StatsWrap — Testing Guide

## Manual Testing Checklist

### 1. Core Functionality
- [ ] Launch app, see home screen with daily summary card
- [ ] Tap FAB → quick log sheet opens
- [ ] Select category (e.g., Fitness), enter value, save
- [ ] Return to home → see updated stat card for that category
- [ ] Tap category card → see full-screen view with share button
- [ ] Tap share → Android share sheet appears
- [ ] Navigate to Log screen → see entry in list
- [ ] Swipe left on entry → delete with undo snackbar
- [ ] Pull-to-refresh on any list → data reloads
- [ ] Navigate to Cards screen → see generated wrap card grid
- [ ] Tap card → full-screen share view
- [ ] Navigate to Insights → see trend charts + insights
- [ ] Navigate to Settings → toggle theme, set reminder time
- [ ] Export data → file saved to Downloads/StatsWrap/
- [ ] Import data → JSON loads correctly

### 2. Edge Cases
- [ ] No data state: shows "Log your first stat!" CTA
- [ ] Streak broken: empathetic message, restart option
- [ ] Large numbers: abbreviate (1.2k, 3.5M) on cards
- [ ] Negative trends: frame positively ("Room to grow!")
- [ ] Empty log list: friendly illustration
- [ ] Card generation with no logs: shows placeholder
- [ ] Reminder time picker: validates HH:mm format
- [ ] Theme toggle: switches between light/dark immediately
- [ ] Orientation change: state preserved via ViewModel

### 3. Share Flow
- [ ] Wrap card renders correctly to bitmap
- [ ] Saved to MediaStore/Pictures/StatsWrap/
- [ ] Share intent includes image/png mime type
- [ ] Recipients can view/share the image
- [ ] No crash if storage permission denied (graceful fallback)

### 4. Database Integrity
- [ ] Log entries survive app restart
- [ ] Categories persist across reinstalls (if cloud sync off)
- [ ] Settings survive app kill
- [ ] Daily wraps generate correctly for time periods
- [ ] Foreign key constraint: deleting category deletes its logs
- [ ] No duplicate logs for same millisecond (UUID unique)

## Automated Testing

### Unit Tests (JUnit + MockK)
Location: `app/src/test/java/com/statswrap/`

**Test classes to create:**
- `CategoryTest` — equals/hashCode/copy, fromJson/toJson
- `LogEntryTest` — timestamp ordering, value validation
- `RepositoryTest` — mock DAOs, verify logStat calls insert
- `InsightsEngineTest` — detectPatterns returns expected strings
- `StreakCalculatorTest` — consecutive day logic
- `CardGeneratorTest` — tagline selection, value calculation
- `DataExporterTest` — JSON serialization matches schema

**Dependencies (add to app/build.gradle.kts):**
```kotlin
testImplementation "junit:junit:4.13.2"
testImplementation "org.mockito.kotlin:mockito-kotlin:5.0.0"
testImplementation "org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0"
```

### Instrumented Tests (AndroidJUnitRunner)
Location: `app/src/androidTest/java/com/statswrap/`

**Test classes to create:**
- `MainActivityTest` — launches app, navigates via bottom nav
- `DatabaseTest` — Room migrations, DAO queries
- `ViewModelTest` — StateFlow updates, repository integration
- `ShareTest` — uses AndroidX Test to verify share intent
- `ThemeTest` — dark/light theme application

**Dependencies:**
```kotlin
androidTestImplementation "androidx.test.ext:junit:1.1.4"
androidTestImplementation "androidx.test.espresso:espresso-core:3.5.0"
androidTestImplementation "androidx.test:core:1.5.0"
androidTestImplementation "androidx.test:rules:1.5.0"
androidTestImplementation "androidx.arch.core:core-testing:2.2.0"
androidTestImplementation "org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0"
```

### Running Tests
```bash
# Unit tests
./gradlew testDebugUnitTest

# Instrumented tests (on emulator/device)
./gradlew connectedDebugAndroidTest

# Generate test coverage
./gradlew createDebugCoverageReport
# See: app/build/reports/coverage/debug/index.html
```

## CI/GitHub Actions (Optional)
Add `.github/workflows/ci.yml`:
```yaml
name: CI
on: [push, pull_request]
jobs:
  build-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - name: Make gradlew executable
        run: chmod +x gradlew
      - name: Run unit tests
        run: ./gradlew testDebugUnitTest
      - name: Run instrumented tests (emulator)
        run: |
          emulator -avd Pixel_4_API_34 -no-window &
          ./gradlew connectedDebugAndroidTest
```

## Performance Testing
- [ ] Launch time < 1.5s (cold start)
- [ ] Frame drops < 16ms (use Android Studio Profiler)
- [ ] Memory leak check: LeakCanary in debug builds
- [ ] DB query performance: Room logging shows < 16ms for common queries
- [ ] APK size < 15MB download (check with `bundletool`)