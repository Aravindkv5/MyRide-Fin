# MyRide Android

An offline-first Android vehicle expense, efficiency, and maintenance tracker built with Jetpack Compose, Material 3, Room, and Firebase.

## Features
- **Multi-Vehicle Garage**: Add and manage **Cars** and **Bikes** (Petrol, Diesel, Electric, CNG, Hybrid) with dedicated stock artwork and odometer tracking.
- **Timeline (Home)**: View lifetime spend, current-year spend, average efficiency, cost per km, and month-grouped history with search and category filters.
- **Interactive Reports**: Filter by `1M`, `3M`, `1Y`, or `All` with interactive Fuel/EV Efficiency Trend, Monthly Expenses, and Expense Breakdown charts—tap any category to inspect its individual spends.
- **Maintenance Reminders**: Schedule odometer- and date-based reminders with urgency tracking and automatic recurring rescheduling on completion.
- **Excel / CSV Import & Export**: Download an import template (`.csv`), import records from `.csv` or `.xlsx`, export all records, or save scoped vehicle reports directly as `.csv`.
- **Display Modes**: Switch between **Dark** (AMOLED), **Light**, and **System default** in Settings.
- **Cloud Sync**: Optional Firebase Email/Password authentication and Cloud Firestore sync for vehicles, records, and reminders.

## Firebase Setup (Optional Cloud Sync)
1. Create a Firebase project at [Firebase Console](https://console.firebase.google.com/).
2. Register an Android app with package name `com.myride.vehicletracker`.
3. Download `google-services.json` and place it in `app/` (excluded from Git via `.gitignore`).
4. Enable **Email/Password** in Firebase Authentication.
5. Create a Cloud Firestore database and publish the rules from `firestore.rules`.

## Build & Test
Open the project in Android Studio and sync Gradle, or run from the terminal:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```
