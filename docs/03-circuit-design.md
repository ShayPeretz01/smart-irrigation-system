# 3. Circuit Design

[← Hardware components](02-hardware-components.md) · [Documentation index](README.md) · [Next: Communication protocols →](04-communication-protocols.md)

## 3.1 Full Electrical Schematic

[![Full electrical schematic](../hardware/schematic/smart-irrigation-schematic-preview.png)](../hardware/schematic/smart-irrigation-schematic-full.jpg)

*Complete system schematic, drawn in EasyEDA. Click the image for the full-resolution version (6885 × 4873 px).*

## 3.2 Circuit Overview

The system controls **three growing environments**, each holding one plant. Each environment has a set of **three sensors** that plug into the main control box through an **RJ-45 connector**.

1. **Soil moisture sensor (SEN0193)** – outputs an analog voltage proportional to the soil moisture. The voltage goes to the **ATmega2560** microcontroller, whose internal 10-bit **ADC** converts it to a digital value.
2. **Air temperature and humidity sensor (DHT22)** – a digital sensor using a single-wire bus. Data travels digitally over a single line using an asynchronous serial protocol.
3. **Light sensor (SI1145)** – detects UV, visible and infrared light. It connects to the microcontroller through the two standard **I²C** lines: **SDA** (data) and **SCL** (clock).

All of this data reaches the main microcontroller, the **ATmega2560**, where it is processed.

The microcontroller board has a **voltage regulator** that converts the unregulated **7–12 V** supply into a stable **5 V**, the microcontroller's supply voltage. There is also a **bypass-capacitor** network that suppresses voltage spikes at the microcontroller's supply input. The ATmega2560 is clocked by a **16 MHz crystal oscillator**.

The microcontroller passes the sensor data over **UART** to a second device, the **ESP8266**, whose job is to upload the data to the **Firebase** cloud over Wi-Fi.

The ESP8266 runs at **3.3 V**, so it too has a voltage regulator that steps 5 V down to 3.3 V.

The **Android application** downloads the data from the cloud, displays it to the user, and runs a calculation based on the environmental readings to decide **which of the three plants needs watering**. For example, if the soil moisture sensor detects low moisture for plant A, the application updates Firebase to indicate that plant A should be watered.

That information is received by the ESP8266 and sent over UART to the ATmega2560.

The microcontroller then sends two pulses on its pins to the **relay** module: one to switch on the **pump** and one to open the **valve**. The relay switches the pump and valve circuits, which run on **12 V**. The relay provides **physical isolation** between the high-current pump/valve circuits and the low-current microcontroller circuit.

The pump pushes water towards the plants, and the valve opens the water path to the specific plant – plant A in this example. As a result of the irrigation, the soil moisture of plant A rises.

### Data-exchange cycle

Once per gateway cycle (a 5 s pause plus the measurement and upload time, see [§7.5](07-firmware-esp8266.md#75-update_to_firebase)), the **ESP8266** (via its **GPIO14** pin) requests sensor data for all three plants from the Arduino by triggering an **interrupt on pin D3**.

Next to each plant there are three sensors:

| Sensor | Protocol | Plant A | Plant B | Plant C |
|---|---|---|---|---|
| Soil moisture – SEN0193 | Analog | A13 | A14 | A15 |
| Air temperature & humidity – DHT22 | Single-wire bus | D31 | D33 | D35 |
| Light – SI1145 | I²C (power-gated) | D23 | D25 | D27 |

The Arduino measures the environmental data, packs it, and sends it from its **TX0** pin over UART to the ESP8266's **RX** pin.

Once the ESP8266 has received the data, it uploads it to the **Firebase Realtime Database**. As soon as the cloud is updated, the Android application pulls the data and displays it to the user.

Using the measured data, the application's algorithm determines whether a particular plant needs watering. The application writes a value to Firebase describing which plants should be watered and which should not.

The ESP8266 reads this value from the cloud and prepares the Arduino to receive it by triggering an **interrupt** (ESP **GPIO12** → Arduino **D2**). The ESP8266 then sends the data (ESP **TX**) to the Arduino (**RX0**).

The Arduino decodes the received value and accordingly opens/closes the valve relays and switches the pump on/off:

| | Pump | Plant A valve | Plant B valve | Plant C valve |
|---|---|---|---|---|
| **Arduino pin** | D46 | D44 | D42 | D40 |
| **Relay input** | Relay 1 – IN1 | Relay 1 – IN2 | Relay 2 – IN1 | Relay 2 – IN2 |

---

## 3.3 Soil Moisture Sensors → Arduino

![Soil moisture sensor connections](../media/circuit/soil-moisture-sensors.png)

Each sensor is powered from **5 V** and connected to **GND**. According to the datasheet, each sensor draws at most **5 mA**.

Pin **A** is the analog output, producing a voltage proportional to the measured moisture, in the range **0–3 V**. It is connected to an Arduino analog input, with a **10 kΩ** resistor from that input to ground. The Arduino's ADC converts the analog value to a digital value represented by **10 bits (1024 levels)**.

This circuit has **two functions**:

1. Deliver the soil moisture reading for each plant's soil.
2. **Detect whether each RJ-45 cable is connected to or disconnected from the main box.**

When one of the RJ-45 connectors is unplugged from the main box, the **A** line of that soil moisture sensor is also disconnected (at the point marked **X** in the schematic). The resistor then acts as a **pull-down**, and the voltage at the Arduino input becomes **0 V**.

The Arduino firmware samples these analog inputs frequently. If the value is small and close to 0, that plant's connector is unplugged. If the value is non-zero, the plant's connector is connected and the value is proportional to the measured soil moisture.

---

## 3.4 Temperature and Humidity Sensors → Arduino

![DHT22 sensor connections](../media/circuit/dht22-sensors.png)

Each sensor is powered from **5 V** and connected to **GND**, and draws at most **2.5 mA**.

The **DATA** pin is used for the single-wire serial communication between the Arduino and the DHT22. Resistors **R1, R2, R3 (10 kΩ)** act as **pull-up** resistors between the DATA line and VCC.

This circuit carries the temperature and air humidity readings from each sensor next to the plants. The output levels are **0 V or 5 V**.

| Sensor | Arduino pin |
|---|---|
| DHT22 – plant A (DATA) | D31 |
| DHT22 – plant B (DATA) | D33 |
| DHT22 – plant C (DATA) | D35 |

---

## 3.5 Light Sensors → Arduino (shared I2C address, power-gated)

![SI1145 light sensor connections](../media/circuit/si1145-light-sensors.png)

According to the datasheet, the **SI1145** is in **OFF mode** when its VDD pin is not connected to a supply, or is held between **−0.3 V and 1.0 V**. In this state **no current flows** through the device, so the SCL and SDA pins of a sensor in OFF mode **do not disturb the I²C bus** shared with other devices.

The system uses **three identical light sensors with the same I²C address**. The ATmega2560 has only one dedicated pair of I²C pins (SCL and SDA), so all three sensors cannot be active on the bus at the same time. To solve this, the design uses the **OFF mode** described above:

- Each sensor's **VDD** is connected to an Arduino **digital pin**.
- To switch a sensor **on**, the Arduino drives that pin **high (5 V)**.
- To switch a sensor **off**, the Arduino puts that pin into **high impedance**.

| Sensor | Arduino pin (sensor VCC) |
|---|---|
| SI1145 – plant A | D23 |
| SI1145 – plant B | D25 |
| SI1145 – plant C | D27 |

Each sensor draws at most **3.5 mA**. The **GND** pins of all light sensors are tied to the Arduino's GND. The **SCL** lines of all light sensors are connected together to the Arduino's SCL pin, and likewise all **SDA** lines are connected to the Arduino's SDA pin.

When the Arduino wants to read a specific light sensor, it **powers that sensor and switches the other two off**. This way, only the active sensor responds to the Arduino's measurement request.

> **Design note:** this power-gating approach keeps the BOM minimal, at the cost of a sensor start-up delay on every read, and it relies on the sensors' power-off behaviour. In a future iteration, an **I²C multiplexer such as the TCA9548A** would be a much more reliable solution: each sensor gets its own channel and stays powered and initialised. See [Known limitations & future improvements](../README.md#known-limitations-and-future-improvements).

---

## 3.6 NodeMCU ESP8266 → Arduino

![ESP8266 NodeMCU connections](../media/circuit/esp8266-nodemcu.png)

The NodeMCU is powered from **5 V** and connected to **GND**.

- The ESP8266 **TX** pin is connected directly to the Arduino **RX0** pin.
- The ESP8266 **RX** pin is connected to the Arduino **TX0** pin **through a resistor divider**.

The Arduino's TX0 outputs **5 V or 0 V**, but according to the datasheet the ESP8266's RX input must not exceed **3.6 V**. To match the voltage levels, a voltage divider is built from three resistors **R4, R5, R6 = 270 Ω**. The RX input takes the voltage across R5 and R6:

$$V_{RX} = V_{TX0}\cdot\frac{R_5 + R_6}{R_4 + R_5 + R_6} = V_{TX0}\cdot\frac{2}{3}$$

- When $V_{TX0} = 5\,V$, RX receives **3.33 V**.
- When $V_{TX0} = 0\,V$, RX receives **0 V**.

In the other direction, the Arduino's inputs must not exceed $V_{CC} + 0.5\,V$, and its logic thresholds are:

$$V_{IH} = 0.6 \cdot V_{CC} \qquad V_{IL} = 0.3 \cdot V_{CC}$$

so the Arduino correctly reads **3.3 V as logic high** and **0 V as logic low** – no level shifting is needed on the ESP TX → Arduino RX0 line.

| ESP8266 pin | Arduino pin | Purpose |
|---|---|---|
| TX | RX0 | UART data, ESP → Arduino |
| RX (via divider) | TX0 | UART data, Arduino → ESP |
| GPIO12 | D2 | Interrupt: "new irrigation command available" |
| GPIO14 | D3 | Interrupt: "send me the sensor data" |

The ESP8266 runs on **3.3 V**, so the NodeMCU board includes a regulator that converts the 5 V from the Arduino's regulator down to 3.3 V. Capacitors **C1** and **C2** improve the regulator's response to sudden load changes and prevent oscillation.

This circuit connects the NodeMCU to the Arduino so data can flow between them. The ESP8266's job is to **upload** the measured plant-environment data to Firebase over Wi-Fi, and to **download** the irrigation commands sent by the application.

---

## 3.7 Pump, Valves and Relays

![Relays, pump and solenoid valves](../media/circuit/relays-pump-valves.png)

Each relay module is powered from **5 V** and connected to **GND**. The **IN** pin of each relay is connected to an Arduino digital pin:

| Load | Arduino pin | MCU port | Relay channel |
|---|---|---|---|
| Pump | D46 | PL3 | Relay 1 – IN1 (COM1/NO1) |
| Valve – plant A | D44 | PL5 | Relay 1 – IN2 (COM2/NO2) |
| Valve – plant B | D42 | PL7 | Relay 2 – IN1 (COM1/NO1) |
| Valve – plant C | D40 | PG1 | Relay 2 – IN2 (COM2/NO2) |

Each relay's **NO** contact is connected to the external **+12 V** supply, and its **COM** contact to the positive terminal of its load (the pump or a valve). The other terminal of every load goes to **ground**. In other words, the relays perform **high-side switching** of the 12 V loads, and the 12 V and 5 V circuits share a common ground.

**How it works (the relay inputs are active-low):**

- When a relay's **IN** pin is **`1`**, the relay is open, the valve circuit is open and no current flows. The valve stays **closed** and no water passes through it. The same applies to the pump, which does not pump water.
- To activate a valve or the pump, the firmware drives its **IN** pin to **`0`**. The relay closes, completing the valve/pump circuit so current flows. The valve **opens** and water passes through it / the pump pumps water.

### Flyback diodes

![Flyback diode across an inductive load](../media/circuit/flyback-diode.png)

A **1N4001** diode is connected in parallel with each valve. When current flowing through a coil is suddenly interrupted, the collapsing magnetic field produces a **high-voltage spike** across the coil. This spike can reach **hundreds of volts**, and it is particularly common in relay coils. A diode used this way – called a **flyback** (freewheeling) diode – protects nearby circuitry by providing a short-circuit path for the spike. It also protects the relay's own mechanical contacts.

Besides the relay's own coil, the valve's **solenoid** is also an electromagnet built from a coil. The voltage spike arises as follows. The voltage across an inductor is proportional to the derivative of the current through it:

$$V = L\cdot\frac{di}{dt}$$

When the relay switches off and the current in the coil stops, the current drops very quickly from full current ($i_F$) to zero, producing a very large negative slope:

$$\frac{di}{dt} = \frac{i_F - i_0}{t_F - t_0} = \frac{0 - i_F}{\Delta t} = \frac{-i_F}{\Delta t}, \qquad \Delta t \to \text{very small}$$

$$V = L\cdot\frac{-i_F}{\Delta t} \;\longrightarrow\; \text{voltage spike}$$

The resulting voltage spike can damage circuitry that cannot withstand such a high voltage.

To deal with this, a **flyback diode is connected in parallel with the coil**: its **cathode** connects to the coil's **positive** lead and its **anode** to the coil's **negative** lead.

While normal (positive) current flows through the coil, it does not pass through the diode. But when the relay switches off and the supply current stops, the voltage spike appears with **reverse polarity** (per the inductor equation). Instead of being forced through the negative lead, the energy circulates through the diode in a loop until it dissipates. In this way the diode protects the rest of the circuit from the spike.

The purpose of this circuit is to regulate soil moisture by sending a command to the relays, closing the circuit between the external supply and the loads: the pump and the selected valves.

> **Design note:** the pump is a brushed DC motor and is also an inductive load, but the as-built schematic has a flyback diode only across the three solenoid valves. Adding a diode (for example a 1N4001 or a Schottky such as a 1N5819) across the pump terminals is a cheap improvement that would further protect the relay contacts. See [Known limitations & future improvements](../README.md#known-limitations-and-future-improvements).

---

## 3.8 Decoupling (Bypass) Capacitors

![ATmega2560 decoupling capacitors](../media/circuit/mcu-decoupling-capacitors.png)

Capacitors in a **bypass** configuration are frequently used to divert unwanted AC signals (such as supply ripple and noise) around a component or group of components. Even a small change in a circuit's supply voltage can cause malfunction.

Supply-voltage variations can result from sudden switching events that draw high current from the supply; the higher the current drawn, the larger the ripple.

By connecting filter capacitors in parallel with a component's supply input, the capacitors **bypass** the high-frequency noise around the component, keeping the DC supply stable.

For the Arduino's microcontroller, the filter capacitors are connected between the power and ground planes and placed **as close as possible** to the device's power/ground pins to minimise the effect of trace inductance. Placing the decoupling capacitors right next to the microcontroller lets them supply charge instantly through a low-inductance path.

---

[← Hardware components](02-hardware-components.md) · [Documentation index](README.md) · [Next: Communication protocols →](04-communication-protocols.md)
