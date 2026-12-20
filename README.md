# MyRide Android project

A personal, offline-first Android vehicle tracker for:
- Suzuki Gixxer SF FI (2018, petrol)
- Vida VX2 Plus (electric)

## Included in this starter
- Jetpack Compose Android UI
- Local Room database
- Fuel / EV charging / service / repair / insurance / other records
- Email/password Firebase Authentication
- Firestore upload and manual cloud download/sync
- INR and kilometre-oriented fields

## Important status
This is the Android Studio source project, not a compiled APK. The build environment used to prepare this archive does not include the Android SDK or Gradle, so an APK could not be compiled here. Open the project in Android Studio to build it.

## Firebase setup for multi-device cloud sync
1. Create a Firebase project at https://console.firebase.google.com/
2. Add an Android app with package name `com.myride.vehicletracker`.
3. Download `google-services.json` and place it in the `app/` folder.
4. In Firebase Authentication, enable **Email/Password**.
5. Create a Cloud Firestore database.
6. Publish the contents of `firestore.rules` in Firestore Rules.
7. Open this project in Android Studio, allow Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).

Use the same email/password account on each device to access the same cloud records.

## Current MVP limitations
- Cloud upload happens when saving while signed in; use SYNC to download cloud records on another device.
- Conflict resolution and automatic background sync are not implemented yet.
- Records are stored locally first. If cloud upload fails, the local record remains safe on the device.
- No automatic odometer-based mileage calculation or scheduled reminders yet; these are good next features.
- Do not put `google-services.json` or Firebase credentials in a public repository.

## Gradle Wrapper bootstrap (Windows)
This archive includes the wrapper properties and a bootstrap helper because the initial archive omitted the Gradle wrapper files. Double-click `setup-gradle-wrapper.bat` once while online. It downloads the official Gradle 8.11.1 wrapper JAR from the Gradle GitHub repository. Then reopen Android Studio and sync. The Gradle distribution itself still needs to download from services.gradle.org; if it times out, try another network or configure your proxy.
