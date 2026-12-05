# Smart Irrigation System

**IoT closed-loop irrigation for three plants: embedded sensing on an Arduino Mega, a Wi-Fi gateway on an ESP8266, a Firebase cloud back end and a custom Android app.**

Arduino Mega 2560 · ESP8266 · Firebase Realtime Database · Android (Java) · C/C++ · I²C · UART · HTTPS/REST

<p align="center">
  <img src="media/renders/system-3d-render.jpg" alt="3D render of the system: a water reservoir with a submersible pump, three potted plants each with a sensor pod and a solenoid valve, and the main control enclosure" width="760"/>
</p>
<p align="center"><sub>System layout (3D render): reservoir and pump, three plants with sensor pods and solenoid valves, and the main controller enclosure.</sub></p>

Practical Engineer final project in Electrical and Electronics Engineering, 2020–2021, by **Shay Peretz** and **Ofir Brener**.

> **Prototype disclaimer.** This project was built as a student prototype in 2021, before AI coding assistants and large language models were in widespread use. The code and hardware design may contain bugs or imperfections. Everything in this repository is provided "as is", without warranty of any kind, and the authors accept no responsibility or liability for any issue, damage or loss arising from the use of the code or hardware.

---

## Overview

The system monitors three plants independently and keeps each plant's soil moisture at a target level set by the user.

- **Sensing.** Each plant has a detachable sensor pod measuring soil moisture, air temperature and humidity, and visible, infrared and UV light: nine sensors in total.
- **Connectivity.** An Arduino Mega reads the sensors, and an ESP8266 uploads the readings over Wi-Fi to a Firebase Realtime Database.
- **Monitoring.** An Android app shows live readings and the history of every parameter.
- **Control.** A 12 V pump and one solenoid valve per plant deliver water, either automatically (closed loop against the user's target) or on demand from the app.
- **Modularity.** Sensor pods plug in over RJ-45 and are detected automatically. Plants can be added or removed while the system is running.

## Engineering Highlights

| Challenge | Solution |
|---|---|
| Three Si1145 light sensors share one fixed I²C address (`0x60`) on a single bus | Each sensor's supply is switched from its own GPIO. Only the sensor being read is powered; the others stay in the datasheet's OFF mode and release the bus. ([§3.5](docs/03-circuit-design.md#35-light-sensors--arduino-shared-i2c-address-power-gated)) |
| Hot-pluggable sensor pods; the firmware originally blocked on missing sensors | A pull-down on each soil-sensor input makes an unplugged pod read ≈0 V. Before every measurement, the firmware builds a 3-bit "connected" mask and skips absent pods. ([§3.3](docs/03-circuit-design.md#33-soil-moisture-sensors--arduino)) |
| 5 V Mega ↔ 3.3 V ESP8266 | A 3 × 270 Ω divider (→ 3.33 V) on the Mega's TX. The ESP's TX meets the Mega's V<sub>IH</sub> = 0.6·V<sub>CC</sub> directly. ([§3.6](docs/03-circuit-design.md#36-nodemcu-esp8266--arduino)) |
| Coordinating two microcontrollers over one UART | The ESP8266 acts as master over two rising-edge interrupt lines. The command is a validated 2-byte frame and the reply a CSV line, with timeouts on both sides. ([Chapter 5](docs/05-software-architecture.md)) |
| Switching 12 V inductive loads from 5 V logic | Relay isolation with high-side switching, and a 1N4001 flyback diode across each solenoid valve. ([§3.7](docs/03-circuit-design.md#37-pump-valves-and-relays)) |
| Closed-loop moisture control | Error = setpoint − measured moisture. A single 3-bit command (A = 1, B = 2, C = 4) drives all valves. ([§1.4](docs/01-overview.md#14-closed-loop-control)) |

## System Architecture

```mermaid
flowchart LR
    subgraph POD["Sensor pod × 3 (RJ-45)"]
        S1["SEN0193<br/>soil moisture"]
        S2["DHT22<br/>temperature, humidity"]
        S3["Si1145<br/>visible, IR, UV"]
    end
    subgraph BOX["Main enclosure"]
        MEGA["Arduino Mega 2560"]
        ESP["ESP8266 NodeMCU"]
        RLY["Relays"]
    end
    S1 -- analog --> MEGA
    S2 -- single-wire --> MEGA
    S3 -- I²C --> MEGA
    ESP -- "UART + 2 IRQ lines" --> MEGA
    MEGA -- UART --> ESP
    MEGA --> RLY
    RLY -- 12 V --> PUMP["Pump"]
    RLY -- 12 V --> VALVES["3 × solenoid valve"]
    ESP <-- "HTTPS / REST" --> FB[("Firebase<br/>Realtime DB")]
    FB <-- "realtime sync" --> APP["Android app"]
```

In each cycle, the ESP8266 reads the latest irrigation command from Firebase and forwards it to the Mega. It then requests a measurement and uploads the 19 values. The app reacts to each update: it compares soil moisture with the user's target and writes the next command. See [Software architecture](docs/05-software-architecture.md).

## Hardware

[![Schematic](hardware/schematic/smart-irrigation-schematic-preview.png)](hardware/schematic/smart-irrigation-schematic-full.jpg)

Full schematic (EasyEDA; click for full resolution). The [hardware folder](hardware/README.md) contains the parts list, pin map and RJ-45 pod pinout, and the [circuit design chapter](docs/03-circuit-design.md) explains each sub-circuit.

<p align="center">
  <img src="media/photos/system-overview-1.jpg" alt="The finished prototype: three potted plants with sensor pods and solenoid valves, a water reservoir with pump, and the control enclosure" width="640"/>
  <br/><sub>The finished prototype.</sub>
</p>

| Sensor pod | Solenoid valve | Pump in reservoir | Enclosure wiring |
|:-:|:-:|:-:|:-:|
| <img src="media/photos/sensor-pod-closeup-1.jpg" width="190" alt="Sensor pod in a pot"/> | <img src="media/photos/solenoid-valve-on-pot.jpg" width="190" alt="Solenoid valve on a plant line"/> | <img src="media/photos/pump-in-reservoir.jpg" width="190" alt="Pump in the reservoir"/> | <img src="media/build-log/main-box-wiring.jpg" width="190" alt="Wiring inside the main enclosure"/> |

## Android App

![App screens](media/screenshots/app-overview.jpg)

Home screen, live plant dashboard, irrigation settings (target moisture, automatic mode, manual watering) and history graph. The UI is in Hebrew, as delivered; the [app documentation](docs/08-android-app.md) translates every label.

## Validation

Each subsystem was measured on the bench against its datasheet values:

| Measurement | Expected | Measured |
|---|---|---|
| Soil sensor output, in water / in air | 0–3 V, lower when wet | 1.21 V / 2.53 V |
| DHT22 current, measuring / idle | ≤ 2.5 mA | 1.5 mA / 20.2 µA |
| ESP8266 supply current | ≈ 80 mA | 86.5 mA |
| Relay output to the 12 V loads | 12 V | 11.86 V |
| Pump current | ≤ 1.5 A | 0.51 A |
| Solenoid valve current | – | 1.046 A |

See [Testing and validation](docs/10-testing-and-validation.md) for the measurement photos and analysis.

## Repository Structure

```
smart-irrigation-system/
├── docs/                 Technical documentation (13 chapters)
├── hardware/             Schematic, parts list, pin map, RJ-45 pinout
├── firmware/
│   ├── arduino-mega/     Sensor and actuator controller (C/C++)
│   └── esp8266-gateway/  Wi-Fi / Firebase gateway (C/C++)
├── android-app/          Android Studio project (Java)
├── firebase/             Database structure and security notes
└── media/                Photos, screenshots, circuit figures, measurements
```

## Getting Started

1. **Hardware:** build from the [schematic and parts list](hardware/README.md).
2. **Firebase:** create a Realtime Database and import [`firebase/database-structure.example.json`](firebase/database-structure.example.json).
3. **Firmware:** replace the `"****"` placeholders in the ESP8266 sketch with your Wi-Fi and Firebase credentials, then flash both boards ([instructions](firmware/README.md)).
4. **App:** add your own `google-services.json` and build in Android Studio ([instructions](android-app/README.md)).

## Known Limitations and Future Improvements

The code and hardware are published as built in 2021. The following areas could be improved in a future iteration:

| Area | Current design | Possible improvement |
|---|---|---|
| Control-loop location | The automatic-mode decision runs in the phone app, and the last command stays in Firebase until the app overwrites it. If the app closes while a plant is being watered, the gateway keeps re-sending that command (one 5 s pulse per cycle). | Run the control loop on the ESP8266, which can read the setpoints from Firebase. Add command expiry and a per-hour watering limit in firmware. |
| Manual watering | The app holds the command for 5 s, while a gateway cycle typically takes more than 15 s, so a request can fall between two polls. | A one-shot command that the gateway clears after executing it. |
| I²C bus management | The three light sensors are switched on one at a time from GPIO pins. This adds about 2 s per reading and relies on the sensors' power-off behaviour. | An I²C multiplexer such as the **TCA9548A**, giving each sensor its own channel: a standard and much more reliable solution. |
| Soil-sensor range | The pull-down used for pod detection loads the sensor's output, reducing the usable range to about 60 ADC counts ([details](docs/10-testing-and-validation.md#101-soil-moisture-sensor-sen0193)). | Detect pods over the spare RJ-45 conductor, remove the pull-down and recalibrate. |
| Pump protection | Flyback diodes are fitted across the three valves but not across the pump motor. | Add a diode across the pump terminals. |
| 5 V power budget | The Mega's on-board regulator (fed from 9 V) also powers the relays, the ESP8266 board and all sensors. | A dedicated 5 V buck converter fed from the 12 V rail. |
| Cloud toolchain | FirebaseArduino with a legacy database secret, and 19 separate HTTPS writes per cycle. | A maintained Firebase client with authentication and security rules, and one JSON write per plant. |

## Documentation

1. [Overview](docs/01-overview.md)
2. [Hardware components](docs/02-hardware-components.md)
3. [Circuit design](docs/03-circuit-design.md)
4. [Communication protocols](docs/04-communication-protocols.md)
5. [Software architecture](docs/05-software-architecture.md)
6. [Arduino Mega firmware](docs/06-firmware-arduino-mega.md)
7. [ESP8266 firmware](docs/07-firmware-esp8266.md)
8. [Android app](docs/08-android-app.md)
9. [Firebase](docs/09-firebase.md)
10. [Testing and validation](docs/10-testing-and-validation.md)
11. [Build log](docs/11-build-log.md)
12. [Engineering challenges](docs/12-engineering-challenges.md)
13. [References](docs/13-references.md)

## Authors

**Shay Peretz** and **Ofir Brener**, equal partners in the design, construction and documentation of the project.

## License

Released under the [MIT License](LICENSE) © 2021 Shay Peretz and Ofir Brener. Third-party libraries and datasheets are credited in the [references](docs/13-references.md#third-party-software-and-licences) and remain under their own licences.

## Legal Notices

- **Attribution and content removal.** Every effort has been made to credit third-party sources and to respect their licences. If you believe any material in this repository infringes your copyright or other rights, please open an issue in this repository's **Issues** tab and the material will be reviewed and removed promptly.
- **Trademarks.** All product names, logos and brands mentioned or visible in this repository, including those of hardware vendors, cloud services and repurposed off-the-shelf items such as the enclosure, are the property of their respective owners. They are used for identification only and do not imply any affiliation with or endorsement by those owners.
- **Safety.** The system combines water, a 12 V pump and mains-powered adapters. Anyone reproducing it does so at their own risk and is responsible for correct wiring, insulation and compliance with local electrical regulations.
