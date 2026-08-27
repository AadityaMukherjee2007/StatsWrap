# Security Policy

## Supported Versions
| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | ✅ Active support  |

## Reporting a Vulnerability
If you discover a security vulnerability in StatsWrap, please report it privately:
- **Email:** security@statswrap.app (after deployment)
- **GitHub:** Open a private security advisory

Do NOT open a public issue for security vulnerabilities.

## Security Model

### Data Privacy
- All data is stored locally on the device by default
- No analytics SDK collects personal data
- No third-party tracking
- Cloud sync is opt-in only (Firebase Auth + Firestore, user-initiated)

### Database Security
- Room database stored in app-private directory (`/data/data/com.statswrap/databases/`)
- Default: unencrypted (acceptable for non-sensitive personal stats)
- Future: optional encryption via AndroidX Security library (`EncryptedSharedPreferences`, `SQLCipher`)

### Network Security
- Only Firebase endpoints (HTTPS) for optional cloud sync
- No raw HTTP connections
- Certificate pinning can be added for Firebase (optional hardening)

### Permissions
| Permission | Why needed |
|---|---|
| `INTERNET` | Firebase Auth + Firestore (opt-in) |
| `ACCESS_NETWORK_STATE` | Check connectivity before Firebase calls |

No permissions for: location, contacts, camera, microphone, SMS, storage (all write operations use MediaStore API which requires no permission on Android 10+).

### SQL Injection Prevention
All database operations use Room's parameterized queries. No raw SQL. No user input ever concatenated into SQL strings.

### Binary / Code Security
- APK signed with your own keystore (release)
- `android:exported` only on `MainActivity` (required for launcher)
- No exported services, receivers, or content providers (except via manifest — none declared)
- ProGuard/R8 minification enabled in release builds (obfuscates class names)

### Third-Party Dependencies
All dependencies are from:
- `google()` (Google AndroidX, Jetpack)
- `mavenCentral()` (open-source libraries)

No closed-source or paid SDKs with unknown telemetry embedded.

### Backup
Android Auto Backup is configured via `res/xml/backup_rules.xml`:
- Database included
- SharedPreferences included
- Excluded: no sensitive external files

## Future Hardening (Roadmap)
- [ ] Add `android:usesCleartextTraffic="false"` when adding network calls
- [ ] Add certificate pinning for Firebase
- [ ] Add `SQLCipher` for database encryption (opt-in)
- [ ] Run `./gradlew dependencyCheck` with OWASP dependency-checker plugin
