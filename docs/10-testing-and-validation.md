# 10. Measurements and Validation

[← Firebase](09-firebase.md) · [Documentation index](README.md) · [Next: Build log →](11-build-log.md)

Every key subsystem was verified on the bench with a digital multimeter (GW Instek GDM-8034), an analog oscilloscope and a laboratory DC power supply.

## Summary

| Test | Expected | Measured | Result |
|---|---|---|---|
| SEN0193 output – sensor in water (≈100 % moisture) | 0–3 V range, low when wet | **1.21 V** | Pass |
| SEN0193 output – sensor in air (≈0 % moisture) | 0–3 V range, high when dry | **2.53 V** | Pass |
| SEN0193 on-board 555 oscillator frequency | ≈884 kHz (calculated) | ≈500 kHz (2 µs period, read off the scope) | See [note](#oscillator-frequency) |
| DHT22 supply current – measuring | ≤ 2.5 mA (datasheet) | **1.5 mA** | Pass |
| DHT22 supply current – idle | ≈ 0 A | **20.2 µA** | Pass |
| ESP8266 NodeMCU supply current | ≈ 80 mA average (datasheet) | **86.5 mA** | Pass |
| Relay output voltage to the loads (12 V supply) | ≈ 12 V | **11.86 V** (≈0.14 V across the relay contacts) | Pass |
| ROB-10455 pump current | ≤ 1.5 A (datasheet) | **0.51 A** | Pass |
| 2W-025-08 solenoid valve current | – | **1.046 A** | Pass |

---

## 10.1 Soil Moisture Sensor (SEN0193)

<img src="../media/measurements/soil-sensor-test-setup.png" alt="Soil sensor test setup" width="260" align="right"/>

The SEN0193 soil moisture sensor is analog. According to the manufacturer, its output pin carries an analog voltage proportional to soil moisture in the range **0–3 V**. Two states were measured: the sensor in a **glass of water** – equivalent to **100 % moisture** – and the sensor held up **in the air**, simulating **dryness – 0 % moisture**.

Results:

| Condition | Output voltage |
|---|---|
| In a glass of water – 100 % | **1.21 V** |
| In the air – 0 % | **2.53 V** |

This confirms the inverse relationship derived in [§2.5](02-hardware-components.md#25-dfrobot-sen0193--capacitive-soil-moisture): wetter soil → higher capacitance → **lower** output voltage.

> **Engineering note:** these readings were taken on the bare sensor. Inside the system, the app's calibration maps raw ADC values of **100 (wet) to 160 (dry)**, i.e. about **0.49–0.78 V**, well below the 1.21–2.53 V measured here. A likely cause is the 10 kΩ pull-down added on each analog input for pod-disconnect detection ([§3.3](03-circuit-design.md#33-soil-moisture-sensors--arduino)), which loads the sensor's high-impedance output stage. The detection works, but the usable range shrinks to about 60 ADC counts. The [future improvements](../README.md#known-limitations-and-future-improvements) lists ways to recover the full range.

<br clear="right"/>

| Dry (in air) | Wet (in water) |
|:-:|:-:|
| ![2.53 V](../media/measurements/soil-sensor-dry-2v53.jpg) | ![1.21 V](../media/measurements/soil-sensor-wet-1v21.jpg) |

### Oscillator frequency

The SEN0193 contains a **TLC555CDR** wired as an astable multivibrator. According to the calculation in the hardware chapter, the square-wave frequency should be about **884 kHz**.

![555 oscillator on the oscilloscope](../media/measurements/soil-sensor-555-oscilloscope.jpg)

The oscilloscope was set to **1 V per division** on the vertical axis and **0.5 µs per division** on the horizontal axis. The image shows that one complete period measures about **2 µs**.

> **Note:** a 2 µs period corresponds to ≈500 kHz, lower than the 884 kHz calculated from nominal component values. Likely contributors are the tolerance of the timing components, the TLC555's internal delays at this high frequency, and the loading of the probe on the timing node. The sensor itself does not depend on the exact frequency, only on its stability.

---

## 10.2 Temperature and Humidity Sensor (DHT22)

<img src="../media/measurements/dht22-current-test-setup.png" alt="DHT22 current test setup" width="260" align="right"/>

According to the manufacturer, the DHT22 draws a maximum supply current of **2.5 mA**, so it was expected to draw at most about 2.5 mA while measuring and close to 0 A when not measuring.

With the ammeter connected, the sensor was found to draw **1.5 mA** while measuring and about **20.2 µA** when idle. These results agree with the initial estimate: when the sensor is not measuring, very little current flows; when it is measuring, it draws more current, within the manufacturer's specification.

<br clear="right"/>

| Measuring | Idle |
|:-:|:-:|
| ![1.50 mA](../media/measurements/dht22-active-current-1mA5.jpg) | ![20.2 µA](../media/measurements/dht22-idle-current-20uA.jpg) |

---

## 10.3 NodeMCU ESP8266

The current drawn by the Wi-Fi module is **86.5 mA**.

![86.5 mA](../media/measurements/esp8266-current-86mA5.jpg)

---

## 10.4 Pump, Valves and Relays

When the relays are commanded by the Arduino to connect the loads to the supply, they deliver about **11.86 V**, even though the external supply is **12 V**. The difference is the voltage drop across the relay:

![11.86 V at the relay output](../media/measurements/relay-output-voltage-11v86.jpg)

The **ROB-10455** pump runs on DC; it receives an operating voltage of **12 V** from the relay and is rated for a maximum operating current of **1.5 A**. The pump current measured with the ammeter is **0.51 A**:

![Pump current 0.51 A](../media/measurements/pump-current-0A51.jpg)

The current of the **2W-025-08** valve measured with the ammeter is **1.046 A**:

![Valve current 1.046 A](../media/measurements/valve-current-1A046.jpg)

### Power-budget takeaway

Based on these measurements, with one valve open plus the pump the 12 V rail must supply roughly **1.05 A + 0.51 A ≈ 1.6 A**; with all three valves open, roughly **3.7 A**. Anyone rebuilding the system should size the 12 V supply accordingly.

---

[← Firebase](09-firebase.md) · [Documentation index](README.md) · [Next: Build log →](11-build-log.md)
