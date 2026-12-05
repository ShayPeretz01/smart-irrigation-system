# 4. Communication Protocols

[← Circuit design](03-circuit-design.md) · [Documentation index](README.md) · [Next: Software architecture →](05-software-architecture.md)

The system uses four protocols, one per link. For each one, this chapter covers how it is used here and the details found by studying the library that implements it.

| Link | Protocol | Library |
|---|---|---|
| Si1145 light sensors → Mega | I²C | Wire, Seeed SI114X |
| Mega ↔ ESP8266 | UART + 2 interrupt lines | Arduino `Serial` |
| DHT22 sensors → Mega | Single-wire serial | Adafruit DHT |
| ESP8266 ↔ Firebase | HTTPS / REST, JSON | ESP8266WiFi, FirebaseArduino |

---

## 4.1 I²C – Si1145 Light Sensors

A two-wire synchronous bus: **SCL** (clock, driven by the master) and **SDA** (bidirectional data). The lines are open-drain, so devices only pull them low, and **10 kΩ pull-ups** (R7, R8) return them to 5 V. The Mega is the master, and every device has a 7-bit address.

**Register read, as performed by the SI114X driver** (e.g. visible light at `0x22`/`0x23`):

```cpp
Wire.beginTransmission(0x60);        // START + address 0x60 + W
Wire.write(0x22);                    // register pointer: ALS_VIS_DATA0
Wire.endTransmission();              // STOP
Wire.requestFrom(0x60, 2);           // START + address + R, read 2 bytes, NACK, STOP
uint16_t value = Wire.read();        // low byte
value |= (uint16_t)Wire.read() << 8; // high byte → 16-bit result
```

**Findings from the library code:**

- `Begin()` first reads register `0x00` and returns `false` until it reads `0x45` (PART_ID), which signals that the sensor has finished power-up. It then calls `Reset()` and `DeInit()` to configure the registers. The firmware loops on `Begin()` after powering each sensor.
- `ReadUV()` returns the **UV index × 100**, so the firmware divides by 100.
- The Wire library buffers at most **32 bytes** per transaction (`BUFFER_LENGTH`). `requestFrom()` silently truncates larger requests, which is irrelevant here (2 bytes) but a common pitfall.

---

## 4.2 UART – Mega ↔ ESP8266

Asynchronous serial at **9600 bps, 8N1** (start bit, 8 data bits, no parity, one stop bit; T<sub>bit</sub> = 1/9600 ≈ 104 µs). TX and RX are crossed between the boards, with a common ground and a resistor divider on the Mega TX → ESP RX line for the 5 V → 3.3 V level shift.

UART alone has no notion of who may talk when, so the link adds **two interrupt lines** that make the ESP8266 the master:

| Line | Meaning | Payload that follows |
|---|---|---|
| ESP GPIO12 → Mega D2 (rising edge) | "A command is coming" | 2 ASCII bytes: `<irrigation mask><enabled-plants mask>`, e.g. `"57"` |
| ESP GPIO14 → Mega D3 (rising edge) | "Measure and reply" | One CSV line from the Mega: `<physical>,A0..A5,B0..B5,C0..C5,\r\n` |

Every mask is a 3-bit value (A = 1, B = 2, C = 4) sent as a single digit `'0'`–`'7'` ([§5.4](05-software-architecture.md#54-state-tables-for-special-variables)). The protocol design, validation and timeouts are described in [Chapter 7](07-firmware-esp8266.md).

---

## 4.3 Single-Wire Bus – DHT22

The DHT22 uses one open-drain data line with a pull-up. The MCU pin switches between output (to send the start pulse) and input (to time the sensor's reply). The bit encoding is in [§2.3](02-hardware-components.md#23-adafruit-dht22--temperature-and-humidity).

**Findings from the Adafruit DHT library code:**

- `read()` refuses to query the sensor more often than every **2 s** (`MIN_INTERVAL`) and returns the cached result instead, unless `force` is set.
- The 40-bit reply is captured with **interrupts disabled** (`InterruptLock`), because the bit values are encoded in pulse lengths of tens of microseconds.
- Each bit is decoded by counting loop iterations of the low and high phases (`expectPulse()`). A bit is `1` if the high phase lasted longer than the low phase. A 1 ms timeout per pulse protects against a missing sensor.
- The checksum (low byte of the sum of bytes 0–3) is checked before the values are accepted. On failure the library returns `NaN`.

---

## 4.4 HTTPS / REST – Firebase Realtime Database

Firebase exposes every database node as a REST resource:

```
https://<project-id>.firebaseio.com/<path>.json?auth=<secret>
```

**Writing a value** (`Firebase.setFloat("PlantA/Air_Humidity", 75.43)`) becomes an HTTP **PUT**:

```http
PUT /PlantA/Air_Humidity.json?auth=**** HTTP/1.1
Host: <project-id>.firebaseio.com
Content-Type: text/plain
Connection: keep-alive
Content-Length: 5

75.43
```

```http
HTTP/1.1 200 OK
Content-Type: application/json; charset=utf-8
Strict-Transport-Security: max-age=31556926; includeSubDomains; preload

75.43
```

**Reading** (`Firebase.getString("Irrigation_commands")`) is the same with **GET** and no body. The response body is the JSON value stored at that path.

**Findings from the library code:**

- `FirebaseArduino::begin()` only stores the host and key. The connection is made per request in `FirebaseRequest::sendRequest()`, which builds the URL with `makeFirebaseURL()` (adds `/`, `.json` and `?auth=`) and reuses the connection (`keep-alive`).
- Each `set*()` call is a **separate HTTPS PUT**, so one gateway cycle performs 19 writes. Batching each plant into one JSON PUT is listed in the [future improvements](../README.md#known-limitations-and-future-improvements).
- `getFloat()` returns 0 on a failed request, which cannot be told apart from a real 0. For this reason, the gateway validates the values it forwards to the Mega.

On the ESP8266 side, `WiFi.begin(ssid, password)` switches the chip to station mode, validates the SSID (≤ 31 characters) and passphrase (≤ 64), stores them (in flash when `persistent` is set), connects and starts DHCP. `WiFi.status()` maps the SDK's connection states (`STATION_GOT_IP`, `STATION_WRONG_PASSWORD`, …) to `WL_CONNECTED`, `WL_CONNECT_FAILED` and so on.

---

[← Circuit design](03-circuit-design.md) · [Documentation index](README.md) · [Next: Software architecture →](05-software-architecture.md)
