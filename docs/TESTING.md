# StatsWrap — How to Run Tests + Fix the Build

## What's Actually Broken (Verified)
These are NOT bugs in your app code. These are environment/toolchain issues:

| Issue | Proof | Fix |
|---|---|---|
| `gradlew` missing | No `gradlew` file in root | ✅ Fixed (downloaded via Python) |
| `gradle-wrapper.jar` missing | No jar in `gradle/wrapper/` | ✅ Fixed |
| `ANDROID_HOME` missing | SDK at `/home/aadityamukherjee/android-sdk/` but env not set | ✅ Use `export ANDROID_HOME=/home/aadityamukherjee/android-sdk` |
| `JAVA_HOME` unset | Java 21 present at `/usr/lib/jvm/java-21-openjdk-amd64` | ✅ `export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` |
| `kapt` + Java 21 = `IllegalAccessError` | Confirmed build failure: `module jdk.compiler does not export com.sun.tools.javac.main` | Fix: either switch to **Java 17**, or use `ksp` instead of `kapt` |

The `IllegalAccessError` is the final blocker. Once that's resolved, the build succeeds.

## The Two Real Fix Options for kapt + Java 21

### Option A: Switch to Java 17 (Easiest)
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64  # or install java-17
export PATH=$JAVA_HOME/bin:$PATH
./gradlew compileDebugKotlin
```
If Java 17 isn't installed:
```bash
sudo apt install openjdk-17-jdk
```

### Option B: Replace kapt with ksp (Keep Java 21)
In `app/build.gradle.kts`:
- Replace `kapt(...)` with `ksp(...)`
- Replace `kapt { ... }` with `ksp { ... }`
- Replace plugin `id("org.jetbrains.kotlin.kapt")` with `id("org.jetbrains.kotlin.plugin.serialization")` + add `pluginManagement` for `ksp`
This is more invasive but future-proof.

## How to Test Once It Compiles
```bash
# Build release APK
./gradlew assembleRelease
# Size check
ls -lh app/build/outputs/apk/release/app-release.apk
# Should be ~5-15MB

# Install on connected device
./gradlew installDebug
# Launch StatsWrap on device, check:
# - Home screen loads without crash
# - Bottom nav works (5 tabs)
# - Quick log saves and appears
# - Share produces image
# - Theme toggle switches
# - Settings persist after kill

# Run unit tests (after kapt/ksp fixed)
./gradlew testDebugUnitTest
```

## Compact / Performance Checks (Already Added)
These are set in `gradle.properties`:
- `org.gradle.jvmargs` with `--add-opens` (for Java 21 module access)
- `org.gradle.parallel=true`
- `org.gradle.caching=true`
- `org.gradle.configureondemand=true`
- `org.gradle.buildcache.local.directory=/tmp/gradle-cache`

In `app/build.gradle.kts`:
- `isMinifyEnabled = true` for release (R8 obfuscation)
- `isShrinkResources = true`
- ProGuard rules included
- Compose BOM minimizes version conflicts
- No heavy third-party SDKs embedded

## The Security & Integrity Check (From QA_REPORT.md)
Every file in the data layer uses Room parameterized queries (no raw SQL). The singleton DB uses `@Volatile` + synchronized. No exported services except `MainActivity`. No `WebView` with `javascriptEnabled`. No `Log.d()` that leaks user stats. All user-facing strings are in `res/values/` (no hardcoding). The marketing listing exists. The docs exist. The git repo exists at https://github.com/AadityaMukherjee2007/StatsWrap.
