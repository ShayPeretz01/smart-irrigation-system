# 12. Engineering Challenges

[← Build log](11-build-log.md) · [Documentation index](README.md) · [Next: References →](13-references.md)

## 12.1 Three Identical I²C Sensors on One Bus

**Problem.** Each plant has an Si1145 light sensor, and all three have the same fixed I²C address (`0x60`). The ATmega2560 has a single I²C bus, so the three sensors cannot be addressed individually.

**Analysis.** The Si1145 datasheet defines an **OFF mode**: with VDD unpowered, the device draws no current and does not load SDA or SCL. Each sensor needs only 3.5 mA, well within what a GPIO pin can source (20 mA recommended).

**Solution.** Each sensor's supply comes from its own GPIO pin (D23 / D25 / D27), while SDA and SCL are shared. To read a plant, the firmware drives that plant's pin HIGH, waits for start-up, polls the PART_ID register until the sensor is ready, reads it, and then returns the pin to high-impedance.

**Result.** Three sensors share one bus with no extra components. The trade-off is ≈2 s of start-up delay per reading and a dependence on the sensors' power-off behaviour. A dedicated **TCA9548A I²C multiplexer** would be the more robust design (see [future improvements](../README.md#known-limitations-and-future-improvements)). → [§3.5](03-circuit-design.md#35-light-sensors--arduino-shared-i2c-address-power-gated)

## 12.2 Hot-Pluggable Sensor Pods

**Problem.** Users may run the system with fewer than three plants. Once the pods became detachable, the firmware blocked while waiting for sensors that were not there, and measurements stopped for every plant.

**Analysis.** The soil sensor is analog and never outputs 0 V while powered. If its line is pulled to ground when the pod is absent, a near-zero reading reliably means "unplugged".

**Solution.** A **10 kΩ pull-down** on each soil-sensor input (R10–R12). Before measuring, `check_connections()` reads the three analog inputs and builds a 3-bit "connected" mask. A plant is measured only if it is both plugged in and enabled by the user, and the mask is also uploaded so the app can lock the switch of an absent plant.

**Result.** Pods can be plugged and unplugged at any time without a restart. The pull-down also reduces the soil sensor's output range ([§10.1](10-testing-and-validation.md#101-soil-moisture-sensor-sen0193)), which is a known trade-off. → [§3.3](03-circuit-design.md#33-soil-moisture-sensors--arduino)

## 12.3 5 V ↔ 3.3 V Logic Between the Two Controllers

**Problem.** The Mega's TX drives 5 V, but the ESP8266 RX input is rated to 3.6 V.

**Solution.** A divider of three 270 Ω resistors gives 5 V × 2/3 ≈ **3.33 V**. In the other direction, the ESP's 3.3 V output is above the Mega's V<sub>IH</sub> of 0.6 × V<sub>CC</sub> = 3.0 V, so it is connected directly. → [§3.6](03-circuit-design.md#36-nodemcu-esp8266--arduino)

## 12.4 Coordinating Two Microcontrollers

**Problem.** Both boards share one UART, and either can be busy for seconds: the ESP8266 waiting on HTTPS, the Mega running a 5 s pump pulse or powering up sensors.

**Solution.** The ESP8266 is the master. Two interrupt lines tell the Mega what is coming ("command" or "send data"), and the Mega's interrupt routines only set flags, with the work done in `loop()`. The command is a validated 2-byte frame. The reply is one CSV line read until its terminator, with timeouts on both sides. → [Chapter 7](07-firmware-esp8266.md)

## 12.5 Pump Selection

The pump is a centrifugal **bilge pump**. It provides a high flow rate but is sensitive to back-pressure, which narrow irrigation tubing creates. It worked for the prototype, but a diaphragm or peristaltic pump would be a better match for drip-style irrigation.

## 12.6 Test Equipment

The lab oscilloscopes available for testing were analog, so I²C and UART traffic could not be captured and decoded. Validation therefore relied on DC measurements of every subsystem and end-to-end functional tests. A logic analyser would allow protocol-level verification in a future iteration.

---

[← Build log](11-build-log.md) · [Documentation index](README.md) · [Next: References →](13-references.md)
