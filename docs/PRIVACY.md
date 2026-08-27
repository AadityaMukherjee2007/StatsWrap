# Privacy Policy

StatsWrap is committed to your privacy.

## What StatsWrap Collects

### Local Data (Default)
StatsWrap stores the following data **on your device only**:
- Stat categories you create or use (name, color, icon)
- Logged values and timestamps (e.g., "Steps: 10,000 on Aug 27, 2026 at 9:00 AM")
- Optional notes attached to log entries
- App settings (theme preference, reminder time)

**We do not collect any of this data.** It never leaves your phone unless you explicitly choose cloud sync.

### Cloud Sync (Opt-In)
If you enable cloud sync (Settings → Cloud Sync):
- Your stat categories and log entries are stored in Firebase Firestore under your Firebase Auth account
- Your data is associated with your Google account
- You can delete your data at any time by deleting your Firebase account

### No Analytics
StatsWrap does NOT include any analytics SDK. We do not know:
- How many people use the app
- Which features are popular
- Device or location information

This is a design choice. We'd rather have zero data than your data.

### Crash Reporting (Optional)
- In debug builds: LeakCanary for memory leak detection (stays on-device)
- In release builds: No crash reporting by default
- You may add Firebase Crashlytics (free tier: unlimited crashes for 3 users, then paid) — not included by default

## Permissions Used
| Permission | Used for | Data shared? |
|---|---|---|
| Internet | Firebase Auth/Firestore (opt-in cloud sync) | Only if you enable cloud sync |
| Network state | Check connectivity before Firebase calls | No |

**No access to:** camera, microphone, contacts, SMS, storage, location, or calendar.

## Your Rights
- **Access:** Export all your data as JSON from Settings
- **Delete:** Uninstall the app to delete all local data
- **Correct:** Edit or delete any log entry at any time
- **Portability:** JSON export gives you your full data at any time
- **Cloud deletion:** Delete your Firebase account to remove cloud data

## Children's Privacy
StatsWrap is not directed at children under 13. We do not knowingly collect data from children.

## Changes to This Policy
We will update this policy before any significant change to data collection. Users will be notified via in-app message on next launch.

## Contact
Privacy questions: privacy@statswrap.app

Effective date: [Set on Play Store release]

Last updated: [Set on Play Store release]
