# 8. Android Application

[← ESP8266 firmware](07-firmware-esp8266.md) · [Documentation index](README.md) · [Next: Firebase →](09-firebase.md)

Source code: [`android-app/`](../android-app) – the complete Android Studio project. Build instructions are in [`android-app/README.md`](../android-app/README.md).

## 8.1 Development Environment

**Android Studio** is Google's official integrated development environment (IDE) for the Android operating system. It is designed specifically for Android development – apps for smartphones, smartwatches and more – and is available for Windows, macOS and Linux. Its official programming language (at the time of the project) is **Java**.

## 8.2 Application Features

1. Display **real-time data** from each sensor set.
2. Display **graphs** summarising the history of temperature, humidity, light intensity and irrigation.
3. Set a **target soil-moisture range** that the system should maintain.
4. **Manual irrigation** on demand.

## 8.3 Screens

![App screens: home, plant dashboard, settings, history graph](../media/screenshots/app-overview.jpg)

*Left to right: home screen, plant dashboard, irrigation settings, history graph. The app's UI is in Hebrew (the strings in the code match these screenshots exactly). English translations of every label are given below.*

### Screen navigation

```mermaid
flowchart TD
    S[Start_Activity] --> A[PlantA]
    S --> B[PlantB]
    S --> C[PlantC]
    A --> ST[Settings]
    B --> ST
    C --> ST
    A --> G[Graph]
    B --> G
    C --> G
```

### Start_Activity – home screen

<img src="../media/screenshots/app-home.jpg" alt="Home screen" width="240" align="right"/>

The opening screen ("**Smart Irrigation System**") has three buttons: **Plant A**, **Plant B** and **Plant C**. Each one opens the corresponding PlantA / PlantB / PlantC screen.

Launching the app also starts the background service (`Service_Background`) that keeps listening to Firebase.

<br clear="right"/>

### PlantA / PlantB / PlantC – plant dashboard

<img src="../media/screenshots/app-plant-dashboard.jpg" alt="Plant dashboard" width="240" align="right"/>

This screen shows the **real-time data** of one plant. Tapping any reading opens a new screen with that parameter's **graph**.

There is also a **Settings** button (gear icon) that opens the Settings screen.

In addition, there is a **switch** that makes the plant **logically active**. However, if that plant's sensor set is **not physically connected** to the system, the plant cannot be switched to active (the switch is locked and shows "Not physically connected").

| Hebrew label (screenshot) | English |
|---|---|
| פעיל | Active |
| נתוני זמן אמת | Real-time data |
| לחות אוויר | Air humidity |
| לחות קרקע | Soil moisture |
| עוצמת אור אינפרא אדום | Infrared light intensity |
| טמפרטורה | Temperature |
| עוצמת קרינת UV | UV radiation intensity |
| עוצמת אור נראה | Visible light intensity |
| השקיה | Irrigation |
| הגדרות | Settings |

<br clear="right"/>

### Settings – irrigation settings

<img src="../media/screenshots/app-settings.jpg" alt="Settings screen" width="240" align="right"/>

A screen containing a **slider** (SeekBar) that sets the **target soil-moisture percentage**. If the soil moisture drops below the target, irrigation is triggered; if the soil moisture is above the target, that plant is not irrigated.

The **automatic operation** switch enables this closed-loop behaviour for the plant.

There is also a button for **manual irrigation** ("Water the plant"), which waters the plant immediately for one 5-second pulse.

| Hebrew label (screenshot) | English |
|---|---|
| הגדרות | Settings |
| פעולה אוטומטית | Automatic operation |
| השקה את הצמח | Water the plant |
| הצמח לא מושקה כרגע | The plant is not being watered right now |

<br clear="right"/>

### Graph – history chart

<img src="../media/screenshots/app-history-graph.jpg" alt="History graph" width="240" align="right"/>

A screen that receives the **name of the parameter** and the **plant number**, and displays the corresponding **graph**. The chart is rendered with **Chart.js** inside a `WebView`, with the sample times on the x-axis.

The **Delete history** button (מחק היסטוריה) clears the stored history for the parameter shown, keeping only the most recent sample. The example shows the **soil moisture** (לחות קרקע) history.

<br clear="right"/>

## 8.4 Source Structure

| File | Type | Responsibility |
|---|---|---|
| [`Start_Activity.java`](../android-app/app/src/main/java/com/example/water_system/Start_Activity.java) | Activity | Home screen; starts the background service and opens the plant screens. |
| [`PlantA.java`](../android-app/app/src/main/java/com/example/water_system/PlantA.java), [`PlantB.java`](../android-app/app/src/main/java/com/example/water_system/PlantB.java), [`PlantC.java`](../android-app/app/src/main/java/com/example/water_system/PlantC.java) | Activity | Real-time readings of one plant, enable/disable switch, navigation to Graph and Settings. |
| [`Settings.java`](../android-app/app/src/main/java/com/example/water_system/Settings.java) | Activity | Target-moisture slider, automatic-mode switch, manual irrigation button. |
| [`Graph.java`](../android-app/app/src/main/java/com/example/water_system/Graph.java) | Activity | History chart (Chart.js in a WebView) and history deletion. |
| [`Plant.java`](../android-app/app/src/main/java/com/example/water_system/Plant.java) | Class | Data model mapped directly from a Firebase `PlantX` node; converts raw soil readings to %. |
| [`Measure.java`](../android-app/app/src/main/java/com/example/water_system/Measure.java) | Class | One timestamped sample for the history graphs. |
| [`Global_Variables.java`](../android-app/app/src/main/java/com/example/water_system/Global_Variables.java) | Singleton | Shared app state; encodes the per-plant flags into the 3-bit values sent to the hardware. |
| [`Service_Background.java`](../android-app/app/src/main/java/com/example/water_system/Service_Background.java) | Service | Firebase listeners, **automatic closed-loop irrigation logic**, history persistence (SharedPreferences + Gson). |

## 8.5 Key Logic

### Closed-loop irrigation (automatic mode)

Implemented in `Service_Background.update_irrigation()`. Each time Firebase reports a new reading for a plant, or the user moves the target slider:

```java
if (realtime_ground_humidity < target_ground_humidity) {
    irrigation_flag = 1;   // too dry -> water this plant
} else {
    irrigation_flag = 0;   // moist enough -> stop
}
Irrigation_commands = irrigation_plant1 + 2*irrigation_plant2 + 4*irrigation_plant3;
```

The combined 3-bit command is written to `/Irrigation_commands`, which the ESP8266 forwards to the Arduino on its next cycle. In terms of the control loop described in [§1.4](01-overview.md#14-closed-loop-control), the app is the **comparator**: it computes the error between the setpoint *R* and the measured value *C* and decides whether to drive the actuator.

### Soil-moisture calibration

The Arduino reports the soil sensor as a raw 10-bit ADC value. `Plant.getGround_humidity_percent()` converts it to a percentage using the project's empirical linear calibration:

$$moisture\,[\%] = 100 - (raw - 100)\cdot\frac{5}{3}, \qquad \text{clamped to } [0,\,100]$$

so a raw reading of **100 → 100 %** (wet) and **160 → 0 %** (dry). (Recall from [§2.5](02-hardware-components.md#25-dfrobot-sen0193--capacitive-soil-moisture) that a wetter soil produces a *lower* sensor voltage.)

### History graphs

Every new reading is appended, with an `HH:mm:ss` timestamp, to an in-memory list per parameter and per plant. Samples are throttled to at most one per plant every ~2 s, and each list keeps the latest 500 samples. The lists are persisted to `SharedPreferences` as JSON via **Gson**, and on start-up `get_historydata()` restores them, so the history survives app restarts.

### Where the control loop runs

The automatic-mode decision runs **inside the app's background service**. Automatic irrigation is therefore active only while the app is running on a connected phone. Moving this logic onto the ESP8266 is the first item in the [future improvements](../README.md#known-limitations-and-future-improvements).

---

[← ESP8266 firmware](07-firmware-esp8266.md) · [Documentation index](README.md) · [Next: Firebase →](09-firebase.md)
