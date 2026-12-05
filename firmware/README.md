# Firmware

[← Back to project README](../README.md)

| Sketch | Target | Role |
|---|---|---|
| [`arduino-mega/smart_irrigation_mega`](arduino-mega/smart_irrigation_mega/smart_irrigation_mega.ino) | Arduino Mega 2560 | Reads 9 sensors in 3 detachable pods; drives the pump and valves |
| [`esp8266-gateway/esp8266_gateway`](esp8266-gateway/esp8266_gateway/esp8266_gateway.ino) | ESP8266 NodeMCU (ESP-12F) | Wi-Fi + Firebase gateway; master of the Mega ↔ ESP link |

Line-by-line walkthroughs: [Arduino Mega](../docs/06-firmware-arduino-mega.md) · [ESP8266](../docs/07-firmware-esp8266.md) · [Protocols and driver libraries](../docs/04-communication-protocols.md)

## Inter-board Protocol

```
ESP8266                                    Arduino Mega
───────                                    ────────────
D6/GPIO12 ── rising edge ────────────────▶ D2 ISR  → "command coming"
TX ── "<irrigation><active>" (2 bytes) ───▶ RX0     → Receive_esp_info() → Activate_Command()

D5/GPIO14 ── rising edge ────────────────▶ D3 ISR  → "send data"
RX ◀── "<phys>,A0..A5,B0..B5,C0..C5,\r\n" ── TX0     ← Send_esp()
        (TX0 → RX through a 3 × 270 Ω divider: 5 V → 3.33 V)
```

UART: 9600 bps, 8N1. Every 3-bit plant mask uses bit 0 = A, bit 1 = B, bit 2 = C.

| Mega pin | Function | | Mega pin | Function |
|---|---|---|---|---|
| D46 | Relay 1 IN1 – pump | | A13 / A14 / A15 | Soil sensors A / B / C |
| D44 | Relay 1 IN2 – valve A | | D31 / D33 / D35 | DHT22 A / B / C |
| D42 | Relay 2 IN1 – valve B | | D23 / D25 / D27 | SI1145 supply A / B / C |
| D40 | Relay 2 IN2 – valve C | | D20 / D21 | I²C SDA / SCL |

## Building

### Arduino Mega

1. Arduino IDE → **Tools ▸ Board ▸ Arduino Mega or Mega 2560**.
2. Install the libraries through the Library Manager:
   - **DHT sensor library** by Adafruit (and its dependency, *Adafruit Unified Sensor*)
   - **Grove – Sunlight Sensor** (`SI114X`) by Seeed Studio
   - `Wire` is built in.
3. Open `arduino-mega/smart_irrigation_mega/smart_irrigation_mega.ino` and upload.
4. **Disconnect the ESP8266 from RX0/TX0 while uploading**, because UART0 is shared with the USB programming port.

### ESP8266

1. Install the **ESP8266 Arduino core** (Boards Manager URL `https://arduino.esp8266.com/stable/package_esp8266com_index.json`) and select **NodeMCU 1.0 (ESP-12E Module)**.
2. Install the libraries:
   - **FirebaseArduino** (GitHub: `FirebaseExtended/firebase-arduino`)
   - **ArduinoJson 5.x** – FirebaseArduino is not compatible with ArduinoJson 6 or later.
3. In `esp8266_gateway.ino`, replace the `"****"` placeholders of `FIREBASE_HOST`, `FIREBASE_AUTH`, `WIFI_SSID` and `WIFI_PASSWORD` with your own values. Don't commit the filled-in file to a public repository.
4. Upload.

> **Toolchain note:** FirebaseArduino and legacy database-secret authentication were the standard approach in 2020–21 but are now deprecated. A modern rebuild would use a maintained client such as *Firebase-ESP-Client* with Firebase Authentication.

## Changes from the Original Sketches

These sketches are the code that ran on the finished system, cleaned up for publication. The pin assignment and overall behaviour are unchanged.

**Arduino Mega**

| Change | Why |
|---|---|
| UV is divided by 100 for **all three** plants (`ReadUV() / 100.0`) | The original divided plant B and C by 100 with integer division, but not plant A. The three plants reported UV on different scales, and B/C lost their fractional part. |
| Interrupt flags declared `volatile` | They are written in ISRs and read in `loop()`; without `volatile` the compiler may cache them. |
| `check_single_connection()` always returns a value | The original fell off the end of the function for an out-of-range argument, which is undefined behaviour. |
| `Receive_esp_info()` discards incomplete or extra bytes | A partial command (for example, after a failed Firebase read) left a byte in the buffer and shifted every later command by one byte. |
| Valve / mask logic written with bit tests (`mask & 0x01` …) instead of lists of characters | Same truth table, easier to verify; invalid characters now mean "water nothing". |
| Removed unused code: `receive_command_array`, a duplicate prototype, an unused `check_connections()` call in setup, commented-out experiments | Dead code |
| Named constants for every pin and timing value; English comments throughout | Readability |

**ESP8266**

| Change | Why |
|---|---|
| Wi-Fi SSID/password, Firebase host and database secret replaced with `"****"` | **Security** – no credentials in the public code |
| The command is forwarded only if both Firebase values are a single digit `0`–`7` | A failed read previously sent one byte or an empty string, de-synchronising the Mega (see above). |
| 20 s timeout while waiting for the Mega's reply | The original waited forever; a Mega reset or loose wire froze the gateway permanently. |
| Reply parsed until the line terminator, with a 3 s inactivity timeout; CR/LF ignored; the value buffer reset every cycle | The original stopped reading as soon as the UART buffer was momentarily empty. It also carried the trailing `\r\n` into the next cycle's first value, and it only worked because each Firebase call happened to be slower than the UART. |
| Removed unused `recived_array` and `physical_flag` | Dead code |

## Verification

- Both sketches pass `g++ -std=gnu++11 -fsyntax-only -Wall -Wextra` against stub headers for the Arduino API and the libraries, with **no warnings**.
- The original sketches pass the same check with the Arduino IDE's automatic prototypes. The only warning is one unused variable.
- The cleaned sketches have **not** been re-flashed to the hardware. Test on the bench before deploying.
