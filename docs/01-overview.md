# 1. Overview and Functional Specification

[Documentation index](README.md) · [Next: Hardware components →](02-hardware-components.md)

<p align="center">
  <img src="../media/renders/system-3d-render.jpg" alt="3D render of the system layout" width="640"/>
</p>

## 1.1 Motivation

Irrigation has to balance two goals: give each plant enough water to thrive, and avoid wasting a limited resource. This project automates that balance for home growers. Each plant is monitored individually, and water is delivered only when that plant's soil is drier than the level the user has chosen.

## 1.2 What the System Does

The system monitors and irrigates **three plants independently** and can be monitored and controlled from anywhere with an internet connection.

- **Sensing:** each plant has a detachable sensor pod that measures **soil moisture**, **air temperature and humidity**, and **visible, infrared and UV light**.
- **Connectivity:** an Arduino Mega reads the sensors, and an ESP8266 uploads the readings over Wi-Fi to a **Firebase Realtime Database**.
- **Monitoring:** an **Android app** shows the live readings and the history of every parameter as graphs.
- **Control:** a 12 V pump and one solenoid valve per plant deliver water. The user chooses, per plant, between:
  - **Automatic mode** – the app compares the measured soil moisture with a target set by the user and waters the plant while it is below that target.
  - **Manual mode** – the user waters the plant on demand from the app.
- **Modularity:** sensor pods plug in over RJ-45 and are detected automatically. Plants can be added, removed or disabled while the system is running.

**Example.** A plant in automatic mode has a target of 60 %. Its soil dries to 45 %. The Mega reports the reading, the ESP8266 uploads it, and the app detects the error and writes an irrigation command to Firebase. The gateway forwards the command, and the Mega opens that plant's valve and runs the pump for a 5-second pulse. This repeats each cycle until the moisture reaches the target.

## 1.3 Role of Each Sensor

| Sensor | What it tells the grower |
|---|---|
| **Soil moisture** (SEN0193) | The amount of water in the soil, and the controlled variable of the irrigation loop. |
| **Air humidity** (DHT22) | Dry air increases transpiration and water demand, while humid air reduces it. |
| **Air temperature** (DHT22) | Ambient temperature around the plant, in °C. |
| **Light** (Si1145) | Visible, infrared and UV exposure. |

## 1.4 Closed-Loop Control

The irrigation is a **closed-loop control system** that holds the soil moisture of each pot near a **setpoint**:

```mermaid
flowchart LR
    R(["R – setpoint<br/>(target moisture, set in the app)"]) --> SUM(("Σ<br/>comparator"))
    SUM -- "error e = R − C" --> CTRL["Controller<br/>(Arduino Mega)"]
    CTRL -- "valve + pump command" --> ACT["Actuator<br/>(pump + valve)"]
    ACT --> PROC["Process<br/>(soil in the pot)"]
    PROC --> C(["C – soil moisture"])
    PROC --> MEAS["Measuring element<br/>(soil moisture sensor)"]
    MEAS -- "measured value" --> SUM
```

| Element | Implementation |
|---|---|
| Setpoint *R* | Target moisture (%), set per plant with a slider in the app |
| Measuring element | SEN0193 capacitive soil sensor, read by the Mega's 10-bit ADC |
| Comparator | The Android app (`Service_Background.update_irrigation()`) |
| Controller | Arduino Mega, which opens the valve and runs the pump |
| Actuator | 12 V pump + the plant's solenoid valve |
| Process | Water content of the soil in the pot |

The controller is an **on/off controller with fixed-length pulses**: while *e* > 0 (soil drier than the target), each cycle delivers one 5-second pulse to that plant. When *e* ≤ 0, it stops.

---

[Documentation index](README.md) · [Next: Hardware components →](02-hardware-components.md)
