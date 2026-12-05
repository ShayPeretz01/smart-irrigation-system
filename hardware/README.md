# Hardware

[← Back to project README](../README.md)

## Schematic

[![Full electrical schematic](schematic/smart-irrigation-schematic-preview.png)](schematic/smart-irrigation-schematic-full.jpg)

- [`schematic/smart-irrigation-schematic-full.jpg`](schematic/smart-irrigation-schematic-full.jpg) – full-resolution export (6885 × 4873 px), drawn in **EasyEDA**.
- [`schematic/smart-irrigation-schematic-preview.png`](schematic/smart-irrigation-schematic-preview.png) – web-sized preview.

A block-by-block explanation of the circuit is in [docs/03-circuit-design.md](../docs/03-circuit-design.md).

**Reading the schematic**

- The ATmega2560 is drawn at chip level, so connections are to physical package pins. The table below gives the matching Arduino pin names. The pin assignment in the schematic, the close-up figures, the firmware and the documentation all agree.
- The ESP8266 is drawn as its ESP-12F module plus a 3.3 V regulator; the build uses a **NodeMCU** board that integrates both, together with the boot-strap resistors and USB interface.
- The relays switch the **high side** of each 12 V load (NO → +12 V, COM → load). Each solenoid valve has a 1N4001 flyback diode.
- Power: the Mega is powered from **9 V** through its on-board 5 V regulator, which also supplies the relay modules, the ESP8266 board and the sensors. The pump and valves run from a separate **12 V** supply with a common ground.

## Bill of Materials

| Qty | Part | Function | Datasheet / reference |
|:-:|---|---|---|
| 1 | Arduino Mega 2560 Rev3 (ATmega2560) | Main controller | [Arduino store](https://store.arduino.cc/arduino-mega-2560-rev3) |
| 1 | Keyestudio KS0389 ESP8266 NodeMCU (ESP-12F) | Wi-Fi / Firebase gateway | [Keyestudio wiki](https://wiki.keyestudio.com/KS0389_keyestudio_ESP8266_WiFi_Development_Board) |
| 3 | DFRobot SEN0193 capacitive soil moisture sensor | Soil moisture (analog) | [DFRobot wiki](https://wiki.dfrobot.com/Capacitive_Soil_Moisture_Sensor_SKU_SEN0193) |
| 3 | Adafruit DHT22 (AM2302) | Air temperature & humidity | [Datasheet](https://cdn-shop.adafruit.com/datasheets/DHT22.pdf) |
| 3 | Seeed Grove Sunlight Sensor (Si1145) | Visible / IR / UV light (I²C) | [Si1145 datasheet](https://www.silabs.com/documents/public/datasheets/Si1145-46-47.pdf) |
| 1 | SparkFun ROB-10455, 12 V 350 GPH submersible pump | Water delivery | – |
| 3 | 2W-025-08 brass solenoid valve, 12 V, normally closed | Per-plant water path | – |
| 2 | 2-channel 5 V relay module (SPDT) | Switch the 12 V loads | – |
| 3 | 1N4001 diode | Flyback protection across each valve | – |
| 3 | 10 kΩ resistor | DHT22 data-line pull-ups (R1–R3) | – |
| 3 | 10 kΩ resistor | Soil-sensor pull-downs / pod-disconnect detection (R10–R12) | – |
| 2 | 10 kΩ resistor | I²C SDA/SCL pull-ups to 5 V (R7, R8) | – |
| 3 | 270 Ω resistor | 5 V → 3.3 V divider on Mega TX0 → ESP RX (R4–R6) | – |
| 3+3 | RJ-45 female connectors + Ethernet cable | Detachable sensor pods | – |
| 1 | 12 V DC supply | Pump and valves | ≥ 4 A suggested, based on the [measured currents](../docs/10-testing-and-validation.md) |
| – | Tubing, T-fittings, adapters, enclosures | Plumbing and housing | – |

## Arduino Mega Pin Map

| Mega pin | Connected to | Direction | Notes |
|---|---|---|---|
| A13 / A14 / A15 | SEN0193 analog out – plant A / B / C | In | 10 kΩ pull-down → reads ≈0 when the pod is unplugged |
| D31 / D33 / D35 | DHT22 DATA – plant A / B / C | I/O | 10 kΩ pull-up to 5 V |
| D23 / D25 / D27 | Si1145 VDD – plant A / B / C | Out / Hi-Z | Power-gating: only one light sensor is on at a time |
| D20 (SDA) / D21 (SCL) | Si1145 SDA / SCL (shared bus) | I/O | All three sensors share address 0x60 |
| D0 (RX0) | ESP8266 TX | In | 3.3 V logic is read correctly as HIGH |
| D1 (TX0) | ESP8266 RX via 3 × 270 Ω divider | Out | 5 V → 3.33 V |
| D2 (INT) | ESP8266 GPIO12 (D6) | In | Rising edge: "command is coming" |
| D3 (INT) | ESP8266 GPIO14 (D5) | In | Rising edge: "send sensor data" |
| D46 (PL3) | Relay 1 IN1 → pump | Out | Relay inputs are active-LOW |
| D44 (PL5) | Relay 1 IN2 → valve A | Out | |
| D42 (PL7) | Relay 2 IN1 → valve B | Out | |
| D40 (PG1) | Relay 2 IN2 → valve C | Out | |

## RJ-45 Sensor-Pod Pinout

Each plant's three sensors live in a small "pod" that plugs into the main box with a standard Ethernet cable (7 of the 8 conductors used):

![RJ-45 pinout](../media/circuit/rj45-sensor-pod-pinout.png)

| Pin | Colour (T568A order) | Signal |
|:-:|---|---|
| 1 | White-green | Si1145 SDA |
| 2 | Green | Si1145 VDD (switched) |
| 3 | White-orange | – |
| 4 | Blue | Si1145 SCL |
| 5 | White-blue | SEN0193 analog out |
| 6 | Orange | DHT22 DATA |
| 7 | White-brown | +5 V (SEN0193, DHT22) |
| 8 | Brown | GND |

## Sub-circuit Close-ups

| Soil sensors | DHT22 sensors | Light sensors |
|:-:|:-:|:-:|
| ![](../media/circuit/soil-moisture-sensors.png) | ![](../media/circuit/dht22-sensors.png) | ![](../media/circuit/si1145-light-sensors.png) |

| ESP8266 link | Relays, pump & valves | MCU decoupling |
|:-:|:-:|:-:|
| ![](../media/circuit/esp8266-nodemcu.png) | ![](../media/circuit/relays-pump-valves.png) | ![](../media/circuit/mcu-decoupling-capacitors.png) |
