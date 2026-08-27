# StatsWrap — Product Specification

## 1. Concept & Vision

**StatsWrap** is a personal metric tracker that transforms your daily life data into stunning, auto-generated shareable "wrapped" cards — the Spotify Wrapped model applied to everything you care about. Users log personal stats (fitness, finances, screen time, sleep, mood, reading, anything), and StatsWrap generates beautiful visual cards that they *want* to screenshot and share. The card IS the growth engine.

**Tagline:** *"Your life, beautifully wrapped."*

## 2. Design Language

| Token | Value |
|---|---|
| Primary | `#6750A4` (Material Purple, Material You baseline) |
| Secondary | `#625B71` |
| Tertiary / Accent | `#7D5260` |
| Surface | `#FFFBFE` / `#1C1B1F` (dark) |
| Error | `#B3261E` |
| Card BG | Gradient: `#6750A4` → `#9A82DB` |
| Text on gradient | `#FFFFFF` |
| Positive stat | `#4CAF50` |
| Negative stat | `#EF5350` |

**Typography:** Roboto (system default via Compose Material3) + custom card fonts loaded from assets.

**Spatial system:** 4dp base unit, 16dp standard padding, 24dp section spacing.

**Motion philosophy:**
- Card generation: scale-in from 0.8 → 1.0 with spring physics (300ms)
- Stats count-up animation: 800ms ease-out number ticker
- Screen transitions: shared element transitions via Compose Animation
- Pull-to-refresh: Material ripple + subtle bounce

**Visual assets:** Material Icons, custom gradient card backgrounds via Canvas/Compose, no paid assets.

## 3. Layout & Structure

```
App Shell (Scaffold + BottomNavigation)
├── Home         → Dashboard with today's summary + quick-add FAB
├── Log          → Metric entry form + recent logs
├── Cards        → Generated wrap cards (grid, shareable)
├── Insights     → Charts + trends over time
└── Settings     → Profile, export, about
```

**Responsive:** Single-column phone layout (primary); tablet gets wider content column. No multi-window needed.

**Navigation:** Jetpack Navigation Compose, bottom nav with 5 tabs.

## 4. Features & Interactions

### Core Features

| # | Feature | Type | Description |
|---|---|---|---|
| 1 | Quick stat log | [CORE] | One-tap entry: select category → enter value → save. Optimized for <5 second entries. |
| 2 | Category system | [CORE] | Predefined categories: Fitness, Finance, Sleep, Mood, Screen Time, Reading, Water, Steps. Each with icon + color. |
| 3 | Wrap card generation | [POLISH] | Auto-generates a beautiful gradient card with the stat value, comparison to last period, and a motivational tagline. One tap to share. |
| 4 | Daily summary card | [POLISH] | On app open, show a "your day at a glance" card. |
| 5 | Trend charts | [CORE] | Line charts per category over 7d / 30d / all time using Compose Canvas. |
| 6 | Insights engine | [POLISH] | AI-free pattern detection: "You slept 2h less than your average this week." Plain text insights, no LLM. |
| 7 | Streak tracking | [CORE] | Daily logging streaks with fire counter on home screen. |
| 8 | Share to any app | [CORE] | Render card to bitmap → share via Android share sheet (no server). |
| 9 | Data export | [CORE] | Export all data as JSON from Settings. Import on reinstall. |
| 10 | Reminder notifications | [POLISH] | Daily reminder at user-set time (using AlarmManager, no Firebase Cloud Messaging). |

### Interaction Details
- **FAB** on Home → quick log bottom sheet (not a new screen)
- **Card tap** → full-screen card view with share button
- **Long-press card** → delete with undo snackbar
- **Swipe on log entry** → delete with undo
- **Empty states** → friendly illustrations + CTA ("Log your first stat!")

### Edge Cases
- No data: show onboarding card with categories
- Streak broken: empathetic message, no guilt, just restart option
- Large numbers: abbreviate (1.2k, 3.5M) on cards
- Negative trends: frame positively ("Room to grow!" not "You're failing")

## 5. Component Inventory

| Component | States |
|---|---|
| StatCard (home tile) | default, highlighted (today's best), empty |
| WrapCard (shareable) | generated, loading (shimmer), shared |
| CategoryChip | unselected, selected, disabled |
| LogEntryRow | default, swiping, deleting |
| InsightBubble | info, positive, neutral |
| BottomNavBar | 5 items, selected indicator |
| QuickLogSheet | category grid → value input → save |
| TrendChart | loading, data, no-data |

## 6. Technical Approach

### Stack
| Layer | Technology |
|---|---|
| Language | Kotlin 1.9.x |
| UI | Jetpack Compose (Material 3) |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Local DB | Room |
| Navigation | Navigation Compose |
| Async | Kotlin Coroutines + Flow |
| Charts | Custom Compose Canvas (no paid library) |
| Image export | Compose `toBitmap()` + `MediaStore` |
| Notifications | AlarmManager + BroadcastReceiver |
| Auth | Firebase Auth (free tier: 50k MAU) — optional, for cloud sync |
| Cloud DB | Firestore (free tier: 1GB storage, 50k reads/day) — optional, for sync |
| Build | Gradle 8.x + AGP 8.x |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 34 (Android 14) |

### Data Model

```
Category(id, name, icon, color, unit)
LogEntry(id, categoryId, value, timestamp, note)
DailyWrap(id, categoryId, periodStart, periodEnd, cardImageUri)
UserSettings(reminderTime, theme, notificationsEnabled)
```

### $0 Architecture Notes
- **Room** for all local persistence (no cost, no sync needed for core)
- **Firebase Auth + Firestore** is opt-in cloud backup — only if user chooses; stays within free tiers at MVP scale
- **No paid APIs** — no OpenAI, no Twilio, no paid SMS
- All computation is on-device

## 7. Monetization Ladder

| Tier | Feature | Price |
|---|---|---|
| Free | Core logging, 5 categories, 10 cards/month, on-device only | $0 |
| Premium ($2.99/mo or $19.99/yr) | Unlimited categories, unlimited cards, custom card themes, cloud sync, export to PDF | $2.99/mo |
| Team ($4.99/mo) | Shared leaderboards, group challenges | $4.99/mo |

## 8. App Store Listing

**Category:** Lifestyle
**Tags:** stats tracker, daily tracker, wrap card, shareable stats, personal metrics
**Screenshots:** 3 card designs × phone + tablet
**Short description (80 chars):** Your life stats, beautifully wrapped.
**Full description:** See `marketing/play-store-listing.md`

## 9. Risks & Mitigations

| Risk | Mitigation |
|---|---|
| Firebase free tier exceeded | Prompt upgrade; export data; never lock users out |
| Card export looks bad on some devices | Test on 5 popular device sizes in CI |
| Users not sharing cards | A/B test card designs; track share events |
| Low Day-7 retention | Push notification reminder at day 3, 7 |
