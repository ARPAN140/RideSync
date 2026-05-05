# 🚗 RideSync

> Real-time ride intent matching for college students

## What is RideSync?

RideSync is a lightweight Android app that lets college students quickly see who's heading to the same destination and coordinate shared rides — all in real-time.

**It is NOT a ride-hailing app.** No payments, no GPS tracking, no driver assignment. Just instant matching.

## Features

- 🎯 **One-tap posting** — Tap OBS, BOT, Metro, or any custom destination
- ⚡ **Real-time updates** — See who's active right now via Firestore listeners
- 💬 **WhatsApp contact** — Message matched users instantly
- 🔒 **College-only** — Restricted to `@college.edu` email domain
- 🕐 **Auto-cleanup** — Posts expire after 30 minutes
- 🚫 **Rate limiting** — 5-minute cooldown between posts
- 🌙 **Dark mode** — Automatic system-based theming

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java |
| UI | XML + Material Design 3 |
| Auth | Firebase Authentication |
| Database | Cloud Firestore (real-time) |
| Min SDK | 24 (Android 7.0) |

## Setup

### 1. Firebase Project
1. Create a project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add Android app with package: `com.ridesync.app`
3. Download `google-services.json` → place in `app/`
4. Enable **Email/Password** authentication
5. Create **Cloud Firestore** database

### 2. Configure Domain
Edit `FirebaseHelper.java`:
```java
public static final String ALLOWED_EMAIL_DOMAIN = "@yourcollege.edu";
```

### 3. Deploy Firestore Rules
Copy `firestore.rules` to Firebase Console → Firestore → Rules

### 4. Create Indexes
Create the composite indexes from `firestore.indexes.json` in Firebase Console

### 5. Build
Open in Android Studio → Sync Gradle → Run

## Project Structure

```
app/src/main/java/com/ridesync/app/
├── activities/    → LoginActivity, RegisterActivity, MainActivity, MatchingActivity
├── adapters/      → ActivePostAdapter, MatchingAdapter
├── models/        → RidePost, User, DestinationCount
└── utils/         → FirebaseHelper, TimeUtils, RidePostManager, CustomDestinationDialog
```

## Firestore Collections

```
users/{userId}     → name, email, phone, branch, year, rideCount
ridePosts/{postId} → userId, userName, userPhone, destination, createdAt, expiresAt, status
```

## License

MIT
