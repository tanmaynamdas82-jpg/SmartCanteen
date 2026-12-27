# SmartCanteen Android App (Java)

Beginner college-project starter app. Includes Customer, Cashier and Admin demo roles; SQLite food menu, cart, order history, cashier completion status, and simulated payment selection.

## Build
- JDK 17
- Android SDK Platform 37
- Android Gradle Plugin 9.5.0
- Gradle 9.6.0

Open this folder in a compatible Android Studio, allow Gradle sync, then run the `app` configuration on an Android device/emulator. Build APK with `gradle assembleDebug`.

## Chromebook ARM64 note
Official Android Studio Linux packages are generally not suitable for an ARM64 Chromebook. This repository includes `.github/workflows/build.yml`: upload the project to a GitHub repository, then open Actions → Build SmartCanteen APK → Run workflow. Download `SmartCanteen-debug-apk` from the completed run's Artifacts.

## Demo access
On launch choose Customer, Cashier, or Admin. This is role selection for a classroom demo, not secure authentication. Payment options are simulations only; no real UPI/online payment is processed.
