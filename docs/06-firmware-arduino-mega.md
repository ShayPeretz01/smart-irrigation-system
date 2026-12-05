# 6. Arduino Mega Firmware

[← Software architecture](05-software-architecture.md) · [Documentation index](README.md) · [Next: ESP8266 firmware →](07-firmware-esp8266.md)

Full source: [`firmware/arduino-mega/smart_irrigation_mega/smart_irrigation_mega.ino`](../firmware/arduino-mega/smart_irrigation_mega/smart_irrigation_mega.ino)

This chapter walks through the firmware function by function. The code has the same behaviour and pin assignment as the code that ran on the finished system, cleaned up as listed in [`firmware/README.md`](../firmware/README.md#changes-from-the-original-sketches).

---

## 6.1 Includes, Pins and Global State

| Code | Explanation |
|---|---|
| `#include <Wire.h>` | The **Wire** library – the I²C master used by the light-sensor driver. |
| `#include "DHT.h"` | The **DHT** library – single-wire communication with the DHT22 sensors. |
| `#include "SI114X.h"` | The **SI114X** library – driver for the SI1145 light sensors. |
| `PIN_PUMP = 46`, `PIN_VALVE_A = 44`, `PIN_VALVE_B = 42`, `PIN_VALVE_C = 40` | Relay inputs, as wired in the [schematic](03-circuit-design.md#37-pump-valves-and-relays): relay 1 IN1/IN2 and relay 2 IN1/IN2. |
| `PIN_IRQ_COMMAND_READY = 2`, `PIN_IRQ_SEND_DATA = 3` | Interrupt inputs driven by the ESP8266 (GPIO12 and GPIO14). |
| `pins_lightsensors[3] = {23, 25, 27}` | Supply pins of the three SI1145 sensors (plants A, B, C). |
| `analog_sensors[3] = {A13, A14, A15}` | Analog inputs of the three soil-moisture sensors. |
| `#define RELAY_ON LOW` / `RELAY_OFF HIGH` | The relay modules are **active-low**. |
| `PUMP_RUN_TIME_MS = 5000` | Length of one irrigation pulse. |
| `CONNECTION_THRESHOLD = 20` | ADC value at or below which a sensor pod is considered unplugged. |
| `char state_of_valves` | The irrigation command received from the ESP8266 (`'0'`–`'7'`). |
| `char active_plant_by_calculations` | The plants enabled by the user (`'0'`–`'7'`). |
| `SI114X light_sensors` | One driver object, shared by the three SI1145 sensors (only one is powered at a time). |
| `DHT humidity_and_temperature_SensorA(31, DHTTYPE)` … `C(35, …)` | The three DHT22 sensors on **D31, D33, D35**. |
| `float resultA[6]`, `resultB[6]`, `resultC[6]` | Measurement results of each plant. |
| `volatile bool send_esp_flag`, `received_esp_flag` | Flags set by the interrupt routines. `volatile` tells the compiler they can change outside the normal program flow. |

**Layout of each `result` array:**

| Index | 0 | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|---|
| Value | Visible light | Infrared | UV index | Air humidity (%) | Temperature (°C) | Soil moisture (raw ADC) |

---

## 6.2 `setup()`

Runs once, after every power-up or reset.

| Code | Explanation |
|---|---|
| `SetUp_Sensors();` | Initialises the UART and the sensors (§6.4). |
| `pinMode(PIN_…, OUTPUT); digitalWrite(PIN_…, RELAY_OFF);` | Configures the four relay pins as outputs and switches the pump and all valves **off**. |
| `pinMode(2, INPUT); attachInterrupt(digitalPinToInterrupt(2), Receive_esp_flag, RISING);` | A rising edge on **D2** runs `Receive_esp_flag()` – "a command is coming". |
| `pinMode(3, INPUT); attachInterrupt(digitalPinToInterrupt(3), Request_from_esp, RISING);` | A rising edge on **D3** runs `Request_from_esp()` – "send the sensor data". |

---

## 6.3 `loop()` and the Interrupt Routines

```cpp
void loop()
{
  if (send_esp_flag)     { send_esp_flag = false;     Send_esp(); }
  if (received_esp_flag) { received_esp_flag = false; Receive_esp_info(); }
}

void Request_from_esp() { send_esp_flag = true; }      // ISR on D3
void Receive_esp_flag() { received_esp_flag = true; }  // ISR on D2
```

`loop()` waits for the entire run of the program for one of the two requests. The interrupt routines do nothing but set a flag. The slow work (sensor reads, `delay()`, `Serial`) runs in `loop()`, outside interrupt context, which keeps interrupt latency minimal and avoids calling blocking functions from an ISR.

---

## 6.4 `SetUp_Sensors()`

| Code | Explanation |
|---|---|
| `Serial.begin(9600);` | Opens UART0 to the ESP8266 at **9600 bps**. |
| `pinMode(pins_lightsensors[i], INPUT);` | Puts the supply pin of every light sensor into **high impedance**, so all three start in OFF mode. |
| `humidity_and_temperature_SensorA.begin();` … `C.begin();` | Initialises the three DHT22 sensors. |

---

## 6.5 `Get_Sunlight_sensors(int plant)`

Reads the SI1145 of one plant (1 = A, 2 = B, 3 = C) into that plant's result array. All three sensors share the I²C address `0x60`, so the function powers only the requested sensor.

| Code | Explanation |
|---|---|
| `switch (plant) { case 1: result = resultA; … }` | Selects the result array of the requested plant. |
| `pinMode(supply_pin, OUTPUT); digitalWrite(supply_pin, HIGH);` | Drives the sensor's supply pin to **5 V** – only this sensor is powered. |
| `delay(1000);` | Gives the sensor time to start up. |
| `if (check_single_connection(plant))` | Reads the sensor only if that plant's pod is plugged in (§6.8). |
| `while (!light_sensors.Begin()) { delay(100); }` | Waits until the sensor reports that it is ready (PART_ID register = `0x45`) and initialises its registers. |
| `result[0] = light_sensors.ReadVisible();` | Visible light. |
| `result[1] = light_sensors.ReadIR();` | Infrared. |
| `result[2] = light_sensors.ReadUV() / 100.0;` | UV index. The library returns the UV index multiplied by 100. |
| `pinMode(supply_pin, INPUT); delay(1000);` | High impedance again – the sensor returns to **OFF mode** and releases the bus. |

---

## 6.6 `GetA()`, `GetB()`, `GetC()`

Each function measures all sensors of one plant.

| Code (plant A) | Explanation |
|---|---|
| `Get_Sunlight_sensors(1);` | Light: indices 0–2. |
| `resultA[3] = humidity_and_temperature_SensorA.readHumidity();` | Air humidity from the DHT22. |
| `resultA[4] = humidity_and_temperature_SensorA.readTemperature();` | Temperature from the DHT22. |
| `resultA[5] = (float)analogRead(analog_sensors[0]);` | Soil moisture from the SEN0193 (raw 10-bit value). |

`GetB()` and `GetC()` are identical, using `SensorB` / `A14` and `SensorC` / `A15`.

---

## 6.7 `Receive_esp_info()` and `Activate_Command()`

**`Receive_esp_info()`** reads the command sent by the ESP8266.

| Code | Explanation |
|---|---|
| `delay(50);` | The ESP8266 raises the interrupt just *before* it transmits. This short wait lets both bytes arrive. |
| `if (Serial.available() >= 2)` | At least **2 bytes** have been received. |
| `state_of_valves = Serial.read();` | First byte: which plants to water. |
| `active_plant_by_calculations = Serial.read();` | Second byte: which plants the user has enabled. |
| `while (Serial.available() > 0) Serial.read();` | Discards any unexpected extra bytes. If fewer than two bytes arrived, they are discarded too, so a partial command can never shift the framing of the next one. |
| `Activate_Command();` | Carries out the irrigation. |

**`Activate_Command()`** waters the plants according to `state_of_valves`, using the [3-bit state table](05-software-architecture.md#54-state-tables-for-special-variables).

| Code | Explanation |
|---|---|
| `mask = state_of_valves - '0'` | Converts the ASCII digit to its 3-bit value. Anything outside `'0'`–`'7'` is treated as 0 – water nothing. |
| `digitalWrite(PIN_VALVE_A, (mask & 0x01) ? RELAY_ON : RELAY_OFF);` | Bit 0 → opens or closes **valve A**. |
| `digitalWrite(PIN_VALVE_B, (mask & 0x02) ? …);` | Bit 1 → **valve B**. |
| `digitalWrite(PIN_VALVE_C, (mask & 0x04) ? …);` | Bit 2 → **valve C**. |
| `if (mask != 0) { digitalWrite(PIN_PUMP, RELAY_ON); delay(PUMP_RUN_TIME_MS); }` | If at least one valve is open, runs the **pump for 5 seconds**. |
| `digitalWrite(…, RELAY_OFF)` ×4 | Switches the pump and all valves **off**. |

---

## 6.8 `check_connections()` and `check_single_connection()`

**`check_connections()`** reports which sensor pods are plugged into the main box.

| Code | Explanation |
|---|---|
| `if (analogRead(analog_sensors[i]) > CONNECTION_THRESHOLD)` | If a pod is unplugged, its soil-sensor line is disconnected and the 10 kΩ pull-down holds the input at ≈0 V, so the reading falls below the threshold. A connected sensor always produces a higher reading. |
| `physical_connection \|= (1 << i);` | Sets bit *i* for every connected pod: A = 1, B = 2, C = 4. |
| `return physical_connection;` | A value from 0 to 7, as in the state table. |

**`check_single_connection(int num_plant)`** returns `true` if the bit of plant 1, 2 or 3 is set in `check_connections()`. Any other argument returns `false`.

---

## 6.9 `Send_esp()`

Measures the plants, packs the results into one line and sends it to the ESP8266.

| Code | Explanation |
|---|---|
| `physical_check = check_connections();` | Which pods are plugged in. |
| `active = active_plant_by_calculations - '0';` | Which plants the user has enabled. |
| `delay(500);` | Short settling time before measuring. |
| `if ((active & 0x01) && (physical_check & 0x01)) GetA(); else resultA[0] = -1;` | Plant A is measured only if it is **both** enabled and plugged in. Otherwise index 0 is set to **−1**, which tells the app that no measurement was taken. |
| *(same for B with bit 1, C with bit 2)* | |
| `all_result += physical_check; all_result += ",";` | First field: the connection mask. |
| three `for` loops | Appends the 6 values of A, B and C, each followed by a comma. |
| `Serial.println(all_result);` | Sends the line through **TX0**, terminated by CR/LF. |

**Example frame** (all three plants connected and enabled):

```
7,260.00,250.00,0.00,50.00,23.00,110.00,271.00,255.00,0.00,70.30,22.00,114.00,261.00,260.00,0.00,68.50,15.80,113.00,
```

---

## 6.10 Timing

A measurement of all three plants takes roughly **7–8 s**: about 2 s per light sensor (power-up and power-down delays), plus the DHT22 reads and the 0.5 s settling delay. If a command to water arrives first, the 5 s pump pulse runs before the measurement starts. The ESP8266 therefore waits up to 20 s for a reply (see [Chapter 7](07-firmware-esp8266.md)).

---

[← Software architecture](05-software-architecture.md) · [Documentation index](README.md) · [Next: ESP8266 firmware →](07-firmware-esp8266.md)
