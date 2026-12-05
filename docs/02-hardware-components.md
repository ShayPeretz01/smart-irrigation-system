# 2. Hardware Components

[← Overview](01-overview.md) · [Documentation index](README.md) · [Next: Circuit design →](03-circuit-design.md)

This chapter covers each component: why it was chosen, the specifications that matter for the design, and the analysis done to integrate it. The full parts list with quantities is in [`hardware/README.md`](../hardware/README.md).

| Component | Role | Interface |
|---|---|---|
| Arduino Mega 2560 Rev3 (ATmega2560) | Main controller: sensors, relays | – |
| Keyestudio ESP8266 NodeMCU (ESP-12F) | Wi-Fi gateway to Firebase | UART + 2 interrupt lines |
| DFRobot SEN0193 ×3 | Capacitive soil moisture | Analog |
| Adafruit DHT22 ×3 | Air temperature and humidity | Single-wire serial |
| Seeed Grove Sunlight Sensor (Si1145) ×3 | Visible / IR / UV light | I²C |
| SparkFun ROB-10455 | 12 V submersible pump | Relay |
| 2W-025-08 solenoid valve ×3 | 12 V normally-closed valve, one per plant | Relay |
| 2-channel 5 V relay module ×2 | Switch the 12 V loads | Digital, active-low |
| RJ-45 connectors and cable | Detachable sensor pod per plant | – |

---

## 2.1 Arduino Mega 2560 Rev3

The Mega was chosen for its pin count: 3 sensor pods need 3 analog inputs, 3 single-wire data lines, 3 switched sensor supplies, the I²C bus, a UART, 2 external interrupts and 4 relay outputs.

| Parameter | Value |
|---|---|
| MCU | ATmega2560, 8-bit AVR, 16 MHz |
| Memory | 256 KB flash · 8 KB SRAM · 4 KB EEPROM |
| I/O | 54 digital (15 PWM) · 16 analog inputs · 6 external interrupts (D2, D3, D18–D21) |
| Interfaces | 4× UART, SPI, I²C (D20/D21) |
| Supply | 7–12 V input, 5 V logic · 20 mA recommended / 40 mA absolute max per pin |
| ADC | 10-bit, 5 V reference → 5 V / 1024 = **4.88 mV per step** |

### Pins used in this project

| Port pin | Arduino | Function |
|---|---|---|
| PE0 / PE1 | D0 (RX0) / D1 (TX0) | UART to the ESP8266 |
| PE4 / PE5 | D2 / D3 | External interrupts from the ESP8266 |
| PD1 / PD0 | D20 (SDA) / D21 (SCL) | I²C bus to the Si1145 light sensors |
| PA1 / PA3 / PA5 | D23 / D25 / D27 | Switched supply of light sensors A / B / C |
| PC6 / PC4 / PC2 | D31 / D33 / D35 | DHT22 data, plants A / B / C |
| PK5 / PK6 / PK7 | A13 / A14 / A15 | Soil moisture, plants A / B / C |
| PL3 | D46 | Relay 1 IN1 – pump |
| PL5 | D44 | Relay 1 IN2 – valve A |
| PL7 | D42 | Relay 2 IN1 – valve B |
| PG1 | D40 | Relay 2 IN2 – valve C |

---

## 2.2 ESP8266 NodeMCU – Wi-Fi Gateway

The Keyestudio NodeMCU board is built around the Ai-Thinker **ESP-12F** module (ESP8266). It runs in **station mode**, joins the local Wi-Fi network and talks to Firebase over HTTPS. It connects to the Mega through its UART and two GPIO lines that trigger interrupts on the Mega.

| Parameter | Value |
|---|---|
| Wi-Fi | IEEE 802.11 b/g/n, 2.4 GHz, integrated TCP/IP stack |
| CPU | 32-bit low-power processor |
| Logic level | **3.3 V** (on-board regulator from 5 V) – RX input max 3.6 V |
| Measured supply current | 86.5 mA (see [testing](10-testing-and-validation.md)) |
| Pins used | TX, RX, GPIO14 (D5), GPIO12 (D6) |

The 3.3 V logic level is why the Mega → ESP line needs a voltage divider ([§3.6](03-circuit-design.md#36-nodemcu-esp8266--arduino)).

---

## 2.3 Adafruit DHT22 – Temperature and Humidity

A polymer capacitive humidity element and a thermistor, read by an internal controller that reports both values over a **single-wire serial** line. Moisture absorbed by the polymer dielectric (εr ≈ 2–15; water vapour ≈ 80) raises the capacitance, which is the basis of the humidity measurement.

| Parameter | Value |
|---|---|
| Supply | 3–5 V, 2.5 mA max (measured: 1.5 mA active, 20 µA idle) |
| Humidity | 0–100 % RH, ±2–5 % |
| Temperature | −40 to 80 °C, ±0.5 °C |
| Sampling | 0.5 Hz (one reading every 2 s) |
| Wiring | 10 kΩ pull-up between DATA and VCC |

**Protocol.** Each transfer is 40 bits: 16 bits RH, 16 bits temperature, 8-bit checksum.

- RH (%) = raw / 10. Temperature (°C) = raw / 10, negative if the MSB is set.
- Checksum = low 8 bits of the sum of the four data bytes.
- Start: the MCU pulls the line low for 1–10 ms, then releases it. The sensor answers with 80 µs low and 80 µs high.
- Bits: each bit starts with ≈50 µs low. The following high period is 26–28 µs for **0** and 70 µs for **1**.

The firmware uses the Adafruit DHT library, which times the pulses with interrupts disabled ([§4.3](04-communication-protocols.md#43-single-wire-bus--dht22)).

---

## 2.4 Si1145 – Visible / IR / UV Light Sensor

The Silicon Labs Si1145 (on Seeed's Grove Sunlight Sensor board) integrates visible and IR photodiodes, an ADC and a DSP. It reports visible light (380–750 nm), infrared (750–950 nm) and a calculated UV index. Two channels are needed because the visible photodiode also responds to IR, so an accurate lux value must compensate using the IR channel.

| Parameter | Value |
|---|---|
| Supply (board) | 3–5.5 V, 3.5 mA |
| Spectral range | 280–950 nm |
| Interface | I²C, fixed 7-bit address **0x60** |
| Key registers | `0x22` ALS_VIS_DATA0 · `0x24` ALS_IR_DATA0 · `0x2C` UV index (×100) |

**The fixed address is the main design constraint:** three identical sensors cannot share one bus. The datasheet states that with VDD unpowered (−0.3 V to 1.0 V) the device is in **OFF mode** and does not disturb the bus. The firmware uses this by powering one sensor at a time from a GPIO pin ([§3.5](03-circuit-design.md#35-light-sensors--arduino-shared-i2c-address-power-gated)). A TCA9548A I²C multiplexer would be the more robust alternative (see [future improvements](../README.md#known-limitations-and-future-improvements)).

### Supply regulation and I²C level shifting on the Grove board

The bare Si1145 needs 1.71–3.6 V, while the system supplies 5 V. The Grove board adds:

- An **XC6206P332MR** 3.3 V linear regulator. A divider samples V<sub>out</sub> into an error amplifier, which drives the series pass transistor, with C1/C2 for noise filtering and C3/C4 for load-transient stability.
- A bidirectional **2N7002 MOSFET level shifter** on SDA and SCL (V<sub>GS(th)max</sub> = 2.5 V, gate tied to 3.3 V):

| Case | Transistor state | Result |
|---|---|---|
| Si1145 pulls its side low (0 V) | V<sub>GS</sub> = 3.3 V > 2.5 V → **on** | 5 V side pulled to 0 V |
| Both sides released | V<sub>GS</sub> ≈ 0 → **off** | 5 V side at 5 V, 3.3 V side at 3.3 V (pull-ups) |
| Mega pulls the 5 V side low | Off, but the **body diode** conducts | 3.3 V side pulled to ≈0 V |

---

## 2.5 DFRobot SEN0193 – Capacitive Soil Moisture

A two-plate capacitive probe whose dielectric is the surrounding soil, so its capacitance follows C = ε₀·εr·A / d. Water raises εr, so wetter soil gives a larger capacitance. Unlike resistive probes, there is no exposed metal to corrode.

| Parameter | Value |
|---|---|
| Supply | 3.3–5.5 V, 5 mA max |
| Output | 0–3 V analog (measured 1.21 V in water, 2.53 V in air) |

**Signal chain analysis.** An on-board XC6206P302 regulator supplies 3 V to a **TLC555** wired as an astable oscillator:

- Charge time constant: τ₁ = (R3 + R4)·C5 = (330 Ω + 1.6 kΩ)·470 pF = 907 ns
- Discharge time constant: τ₂ = R4·C6 = 1.6 kΩ·470 pF = 725 ns
- Period: T = (τ₁ + τ₂)·ln 2 = 1.13 µs → f ≈ **884 kHz** (≈500 kHz measured; see [testing](10-testing-and-validation.md#101-soil-moisture-sensor-sen0193))

The square wave drives R2 and C<sub>probe</sub>, which form an RC circuit. A larger C<sub>probe</sub> (wetter soil) charges more slowly, so the peak voltage drops. A 1N4148 diode and an R1 ∥ C3 network then act as a peak detector:

> wetter soil → larger C<sub>probe</sub> → lower peak → **lower output voltage**

---

## 2.6 Pump, Valves and Relays

| Part | Key data | Notes |
|---|---|---|
| **SparkFun ROB-10455** pump | 12 V · 1.5 A max (0.51 A measured) · 350 GPH · 0.75" outlet | Centrifugal bilge pump. It must be submerged and is sensitive to back-pressure, so a diaphragm pump would suit narrow irrigation tubing better. |
| **2W-025-08** solenoid valve | 12 V ±10 % · normally closed · 0–145 PSI · 2.5 mm orifice · brass (1.046 A measured) | The coil lifts the plunger against a spring while energised. Closing on power loss is the fail-safe state. |
| **2-channel relay module** ×2 | 5 V coil · SPDT (COM / NO / NC) · active-low input | Galvanic isolation between the 5 V logic and the 12 V loads. Wired **COM → load, NO → +12 V** (high-side switching). |

The valves and pump are inductive loads, so each solenoid valve has a **1N4001 flyback diode** ([§3.7](03-circuit-design.md#37-pump-valves-and-relays)).

---

[← Overview](01-overview.md) · [Documentation index](README.md) · [Next: Circuit design →](03-circuit-design.md)
