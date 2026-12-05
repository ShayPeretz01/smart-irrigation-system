# Documentation

[← Back to project README](../README.md)

Technical documentation of the Smart Irrigation System, adapted from the original 2021 project report.

| # | Chapter | Contents |
|:-:|---|---|
| 1 | [Overview](01-overview.md) | Motivation, features, operating modes, closed-loop control model |
| 2 | [Hardware components](02-hardware-components.md) | Component selection, specifications, pin usage, sensor signal-chain analysis |
| 3 | [Circuit design](03-circuit-design.md) | Full schematic and each sub-circuit: pod detection, I²C power-gating, level shifting, relays, flyback protection |
| 4 | [Communication protocols](04-communication-protocols.md) | I²C, UART, single-wire bus and HTTPS/REST as used in the system, with findings from the driver libraries |
| 5 | [Software architecture](05-software-architecture.md) | Data flows, sequence diagram, flowcharts, shared 3-bit state encoding |
| 6 | [Arduino Mega firmware](06-firmware-arduino-mega.md) | Sensor and actuator controller, function by function |
| 7 | [ESP8266 firmware](07-firmware-esp8266.md) | Wi-Fi / Firebase gateway, function by function |
| 8 | [Android app](08-android-app.md) | Screens, classes, automatic-irrigation logic, calibration, history graphs |
| 9 | [Firebase](09-firebase.md) | Database structure and node reference |
| 10 | [Testing and validation](10-testing-and-validation.md) | Bench measurements of every subsystem against datasheet values |
| 11 | [Build log](11-build-log.md) | Timeline, build photos, RJ-45 pod pinout |
| 12 | [Engineering challenges](12-engineering-challenges.md) | Problems encountered during development and how they were solved |
| 13 | [References](13-references.md) | Bibliography and third-party licences |

Photos, screenshots, schematics and measurement captures are the project's own. Figures that the original report reproduced from third-party datasheets are not redistributed; the [references](13-references.md) link to the original sources.
