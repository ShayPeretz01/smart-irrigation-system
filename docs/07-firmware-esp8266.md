# 7. ESP8266 Gateway Firmware

[← Arduino Mega firmware](06-firmware-arduino-mega.md) · [Documentation index](README.md) · [Next: Android app →](08-android-app.md)

Full source: [`firmware/esp8266-gateway/esp8266_gateway/esp8266_gateway.ino`](../firmware/esp8266-gateway/esp8266_gateway/esp8266_gateway.ino)

> In this public version, the Wi-Fi and Firebase credentials in the sketch are replaced with `"****"`. Fill in your own values before flashing.

---

## 7.1 Includes and Global Definitions

| Code | Explanation |
|---|---|
| `#include <ESP8266WiFi.h>` | The **ESP8266WiFi** library – Wi-Fi station mode. |
| `#include <FirebaseArduino.h>` | The **FirebaseArduino** library – reads and writes the Firebase database over HTTPS. |
| `#include <ArduinoJson.h>` | The **ArduinoJson** library – JSON handling used by FirebaseArduino. |
| `#define FIREBASE_HOST "****"`, `FIREBASE_AUTH`, `WIFI_SSID`, `WIFI_PASSWORD` | The database address, its authentication key, and the Wi-Fi network name and password (masked as `"****"`). |
| `PIN_IRQ_SEND_DATA = D5`, `PIN_IRQ_COMMAND_READY = D6` | Interrupt outputs to the Mega: GPIO14 → D3 and GPIO12 → D2. |
| `CYCLE_DELAY_MS = 5000` | Pause between sending a command and requesting a measurement. |
| `REPLY_TIMEOUT_MS = 20000` | Maximum wait for the Mega to start replying. |
| `INTER_CHAR_TIMEOUT_MS = 3000` | Maximum silence allowed inside one reply. |
| `branch[6] = {"Visible_Light", "IR", "UV", "Air_Humidity", "Temperature", "Ground_Humidity"}` | The child nodes ("branches") of each plant in Firebase, in the order the Mega sends them. |
| `branch_plant[3] = {"PlantA/", "PlantB/", "PlantC/"}` | The parent node of each plant. |

---

## 7.2 `setup()`

Runs once, after every power-up or reset of the ESP8266.

| Code | Explanation |
|---|---|
| `Serial.begin(9600);` | UART to the Mega at **9600 bps**. |
| `WiFi.begin(WIFI_SSID, WIFI_PASSWORD);` | Puts the ESP8266 in **station** mode and connects to the access point. |
| `while (WiFi.status() != WL_CONNECTED) { delay(500); }` | Waits, checking every **500 ms**, until the connection is established. |
| `Firebase.begin(FIREBASE_HOST, FIREBASE_AUTH);` | Stores the database address and key used by every later request. |
| `pinMode(D5, OUTPUT); pinMode(D6, OUTPUT); digitalWrite(…, LOW);` | Configures the two interrupt lines as outputs, initially **low**. |

---

## 7.3 `loop()`

| Code | Explanation |
|---|---|
| `Get_from_firebase();` | Downloads the command from Firebase and forwards it to the Mega. |
| `delay(CYCLE_DELAY_MS);` | Waits **5 seconds**. |
| `Update_to_firebase();` | Requests a measurement from the Mega and uploads it. |

---

## 7.4 `Get_from_firebase()`

| Code | Explanation |
|---|---|
| `irrigation = Firebase.getString("Irrigation_commands");` | Reads the **irrigation command** – which plants to water. |
| `active = Firebase.getString("active_plant_by_calculations");` | Reads the **enabled plants**. |
| `if (!is_plant_mask(irrigation) \|\| !is_plant_mask(active)) return;` | Forwards the command only if both values are a single digit `'0'`–`'7'`. If a request fails, nothing is sent this cycle, so the Mega never receives a partial command. |
| `digitalWrite(D6, HIGH);` | Rising edge on **D6** → interrupt on Mega **D2**: "a command is coming". |
| `Serial.print(irrigation + active);` | Sends the **2-byte** command. |
| `digitalWrite(D6, LOW);` | Returns the line to idle. |

---

## 7.5 `Update_to_firebase()`

| Code | Explanation |
|---|---|
| `while (Serial.read() != -1) {}` | Empties the receive buffer of anything left over. |
| `digitalWrite(D5, HIGH);` | Rising edge on **D5** → interrupt on Mega **D3**: "send me the sensor data". |
| `while (Serial.available() == 0) { if (timeout) { …; return; } yield(); }` | Waits for the first byte of the reply. The wait can include a 5 s irrigation pulse, so up to 20 s is allowed. On timeout, the cycle is abandoned and retried on the next pass. `yield()` keeps the ESP8266's Wi-Fi stack and watchdog serviced. |
| `physical = Serial.read(); Firebase.setString("physical_connections", …)` | First field: which pods are plugged in. It is uploaded to **`/physical_connections`**. |
| main `while` loop | Reads the rest of the line character by character, until `'\n'` or until no data has arrived for 3 s. |
| `if (c == '\r') continue;` | Ignores the carriage return of the line terminator. |
| `if (c == ',')` | A comma ends a value. The first comma, after the physical-connections digit, is skipped. |
| `Firebase.setFloat(branch_plant[j] + branch[i], received.toFloat());` | Uploads the value to the correct node, e.g. `PlantB/Temperature`. |
| `if (++i == 6) { i = 0; j++; }` | After the six values of a plant, moves on to the next plant. |
| `else received += c;` | Rebuilds the current value character by character. |
| `digitalWrite(D5, LOW);` | Returns the line to idle. |

### Resulting mapping

| Position in UART frame | Firebase path |
|---|---|
| 0 | `/physical_connections` |
| 1 – 6 | `/PlantA/Visible_Light`, `/IR`, `/UV`, `/Air_Humidity`, `/Temperature`, `/Ground_Humidity` |
| 7 – 12 | `/PlantB/…` (same six fields) |
| 13 – 18 | `/PlantC/…` (same six fields) |

### Cycle time

Each cycle is the 5 s pause, plus the Mega's measurement (≈7–8 s, plus a 5 s pump pulse when watering), plus two HTTPS reads and 19 HTTPS writes. In total, a complete cycle typically takes **well over 15 seconds**. This matters for the manual-irrigation behaviour described in the [known limitations](../README.md#known-limitations-and-future-improvements).

---

[← Arduino Mega firmware](06-firmware-arduino-mega.md) · [Documentation index](README.md) · [Next: Android app →](08-android-app.md)
