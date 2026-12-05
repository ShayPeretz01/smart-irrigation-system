# Android App – "Water_System"

[← Back to project README](../README.md) · [Full app documentation](../docs/08-android-app.md)

![App screens](../media/screenshots/app-overview.jpg)

A Java Android app that shows live sensor data for each plant and plots history graphs. It also lets the user set a target soil-moisture level, switch on **automatic closed-loop irrigation**, or water a plant manually. It talks to the hardware only through the **Firebase Realtime Database**.

The UI is in **Hebrew**, exactly as in the finished product and the screenshots. Code comments are in English, and the [app documentation](../docs/08-android-app.md#83-screens) translates every on-screen label.

## Project Layout

This folder is the complete Android Studio project.

```
android-app/
├── build.gradle, settings.gradle, gradle.properties, gradlew(.bat), gradle/wrapper/
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/example/water_system/
        │   ├── Start_Activity.java      Home screen (Plant A / B / C); starts the background service
        │   ├── PlantA/B/C.java          Live dashboard of one plant
        │   ├── Settings.java            Target-moisture slider, auto mode, manual "water now"
        │   ├── Graph.java               History chart (Chart.js in a WebView)
        │   ├── Plant.java               Firebase data model + raw ADC → % calibration
        │   ├── Measure.java             Timestamped sample for the graphs
        │   ├── Global_Variables.java    App-wide singleton; 3-bit plant masks
        │   └── Service_Background.java  Firebase listeners, auto-irrigation control loop, history
        └── res/                         Layouts (Hebrew UI text), icons, themes
```

## Building

| | |
|---|---|
| Toolchain (2021) | Android Gradle Plugin 4.1.1 · Gradle 6.5 (wrapper) · JDK 8 or 11 |
| SDK | compileSdk / targetSdk 30 · minSdk 16 |
| Libraries | AndroidX AppCompat, Material, ConstraintLayout · Firebase BoM 26.5 (Realtime Database, Analytics) · Gson 2.8.6 |

1. Create a Firebase project with a Realtime Database and register an Android app with package name `com.example.water_system`.
2. Download its **`google-services.json`** into `android-app/app/`. The file is git-ignored and must never be committed.
3. Open `android-app/` in Android Studio (an older release, or let it upgrade AGP when prompted) and run.
4. Optionally seed the database with [`firebase/database-structure.example.json`](../firebase/database-structure.example.json).

## Changes from the Original Project

The project is the original Android Studio project from the finished system, with these changes:

| Change | Why |
|---|---|
| Removed `google-services.json` and `local.properties` | They contain the Firebase project's identifiers and API key, and a local machine path. |
| Null checks on every Firebase read | On a fresh or partially filled database, `Integer.parseInt(null)` or a null `Plant` crashed the app. |
| Settings screen only shows the irrigation status of **its own** plant | The background service updated the status label for every plant, so the screen for plant B could show plant A's state. |
| "Delete history" on an empty series no longer crashes | `list.get(size - 1)` on an empty list threw an exception. |
| Tapping the "השקיה" (irrigation) row no longer opens an empty graph | That row has no history series. |
| History throttled per plant and capped at 500 samples per series; `apply()` instead of `commit()` | One shared timer across the three plants could drop samples, the stored JSON grew without limit, and every sample triggered a synchronous disk write on the UI thread. |
| Removed debug `Log.e(...)` calls, an unused internal-Gson import and an unused date formatter; replaced a placeholder label ("shalom") with a design-time `tools:text` | Dead or debug code |
| `mavenCentral()` added ahead of `jcenter()`; duplicate `apply plugin` line removed | JCenter is read-only, and the plugin was applied twice. |
| English class and method documentation | Readability |

## Verification

All Java sources were compiled with `javac` against API stubs for Android, AndroidX, Firebase and Gson, with an `R` class generated from the real layouts. Every class type-checks, and every `R.id` / `R.layout` reference resolves. A full Gradle build needs the Android SDK and your own `google-services.json`, so it was not run here. Build it once in Android Studio before publishing an APK.
