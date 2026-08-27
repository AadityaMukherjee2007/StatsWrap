# StatsWrap — Bug & Integrity Checklist

## Before Every Commit (Feedback Loop)

### Integrity Checks
- [ ] All Kotlin files compile (`./gradlew compileDebugKotlin` passes)
- [ ] No syntax errors or missing imports in new files
- [ ] Room schema is valid (`./gradlew compileDebugKotlin` validates annotations)
- [ ] Data models have valid `@Entity`, `@Dao`, `@Database` annotations
- [ ] Singleton database uses `@Volatile` + synchronized correctly
- [ ] Repository uses `Flow` for reactive reads, `suspend` for writes
- [ ] No null pointer exceptions in ViewModel initialization (use `hiltViewModel()`)

### Security Checks
- [ ] All SQL uses Room parameter binding (`@Query("... WHERE id = :id")` — safe)
- [ ] No raw SQL strings concatenated with user input
- [ ] No `WebView` with `setJavaScriptEnabled(true)` (none used — safe)
- [ ] No file permissions granted unnecessarily (only INTERNET + ACCESS_NETWORK_STATE)
- [ ] Database file stored in app-private directory (default with Room)
- [ ] Data export uses `ContentResolver` with `WRITE_EXTERNAL_STORAGE` if needed (else use `MediaStore` — we use MediaStore which is safer)
- [ ] No hardcoded secrets (API keys, tokens) in source
- [ ] No log statements that expose user stats (check `Log.d()` usage)
- [ ] No `Exported` activity or service (only `MainActivity` with `exported=true` — correct for launcher)

### Bug Checks
- [ ] App launches without crash (test on Android 8+ emulator)
- [ ] Bottom navigation works (all 5 tabs navigate correctly)
- [ ] Quick log saves and appears in list
- [ ] Card generation produces valid image
- [ ] Share produces working intent
- [ ] Theme switch applies immediately without restart
- [ ] Settings persist after app kill (check `Room` + `SharedPreferences` if used)
- [ ] No memory leaks: `LifecycleObserver`, no static references to Activity/Context
- [ ] No crash on rotation (ViewModel survives)

### Integrity Testing Commands
```bash
# Compile everything
./gradlew compileDebugKotlin

# Lint for bugs
./gradlew lintDebug

# Check for unused resources / missing translations
./gradlew lintDebug | grep -i "missing\|unused\|typo"

# Unit test all DAOs
./gradlew testDebugUnitTest --tests "*Dao*"

# Build debug APK (no errors)
./gradlew assembleDebug
```

## Security Audit Points
1. **Data Privacy:** User stats are local-only by default; cloud sync is opt-in. No PII collected.
2. **Encryption:** Add AndroidX Security library (`EncryptedSharedPreferences`, `EncryptedFile`) if storing sensitive settings.
3. **Network:** Only Firebase (optional) and MediaStore access required. No third-party analytics SDK embedded.
4. **Permissions:** Minimal. Only INTERNET and ACCESS_NETWORK_STATE declared.
5. **Backup:** Auto Backup rules include database and preferences (secure by default with Android Backup Service).