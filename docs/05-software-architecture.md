# 5. Software Architecture

[← Communication protocols](04-communication-protocols.md) · [Documentation index](README.md) · [Next: Arduino Mega firmware →](06-firmware-arduino-mega.md)

## 5.1 Overview

The project consists of **three programs**:

| Program | Runs on | Language | Source |
|---|---|---|---|
| Sensor & actuator firmware | Arduino Mega 2560 (ATmega2560) | C/C++ (Arduino) | [`firmware/arduino-mega`](../firmware/arduino-mega) |
| Wi-Fi / cloud gateway firmware | ESP8266 NodeMCU | C/C++ (Arduino core for ESP8266) | [`firmware/esp8266-gateway`](../firmware/esp8266-gateway) |
| Monitoring & control app | Android phone | Java (Android Studio) | [`android-app`](../android-app) |

The software is easiest to explain in two parts – one for each direction of data flow.

**Part 1 – Application → Arduino (commands).**
The goal is for the Arduino to receive the command from the application: **which plant(s) to water**, and the value representing **which sensor sets are enabled** (as selected by the user).

The application writes both values to the **Firebase** database, and as a result they are also updated on the **ESP8266**.

Note that the **ESP8266 acts as the master** and the **Arduino as the slave**: the ESP8266 asks the Arduino to perform specific actions by means of **interrupts** (shown as red arrows in the original flowchart, and as the interrupt lines in the diagrams below).

After the ESP8266 receives the value from the application, it sends a trigger that fires an **interrupt** on the Arduino. The interrupt runs a function that receives the transmitted data and then evaluates a series of `if` statements according to which the system actually carries out the irrigation.

If the value says a particular plant should be watered, the Arduino opens that plant's **valve** and runs the **pump for 5 seconds**, after which both are switched off. If the value says no plant needs watering, no irrigation takes place and all valves and the pump stay off.

**Part 2 – Arduino → Application (telemetry).**
The goal is to measure the plants' environmental data with the sensors driven by the Arduino, and deliver that data to the application.

To do this, the ESP8266 sends a trigger that fires a different **interrupt** on the Arduino. That interrupt runs a function that first checks **which sensor sets are connected** to the system. For each connected set, a (relatively) involved process powers up that plant's sensors and reads their data.

Once data has been collected from all the sensors, it is packed into a **single string** and sent over **UART** to the ESP8266.

Immediately after receiving the data, the ESP8266 uploads it to the **Firebase** database.

As soon as the cloud is updated, the application downloads all the data and displays it on screen. In addition, the incoming data is processed to decide whether any plant should be watered in the next cycle.

And from there, the whole cycle repeats.

## 5.2 System Sequence

```mermaid
sequenceDiagram
    autonumber
    participant App as Android App
    participant FB as Firebase RTDB
    participant ESP as ESP8266 (master)
    participant MEGA as Arduino Mega (slave)

    Note over App,FB: User sets target moisture range,<br/>enabled plants and manual/auto mode
    App->>FB: Write irrigation_commands, active_plants
    loop every gateway cycle (5 s pause + measurement + upload)
        ESP->>FB: GET irrigation command + active plants
        ESP->>MEGA: GPIO12 → D2 interrupt ("command ready")
        ESP->>MEGA: UART: 2 digits (irrigation, active plants)
        MEGA->>MEGA: Open selected valves + run pump 5 s
        ESP->>MEGA: GPIO14 → D3 interrupt ("send sensor data")
        MEGA->>MEGA: Detect connected pods,<br/>read DHT22 / SI1145 / SEN0193
        MEGA-->>ESP: UART: packed sensor string
        ESP->>FB: PUT each value to /PlantA, /PlantB, /PlantC
    end
    FB-->>App: Realtime update (ValueEventListener)
    App->>App: Update UI + graphs,<br/>compare moisture to setpoint (auto mode)
    App->>FB: Write new irrigation command
```

## 5.3 General Flowchart

The original report contains one combined flowchart for all three programs. It is reproduced here in English, split by subsystem for readability.

### Android application

```mermaid
flowchart TD
    A1["Receive data from Firebase"] --> A2["Display the data on the phone screen"]
    A2 --> A3{"Did the user select<br/>manual mode?"}
    A3 -- Yes --> A4["Actions decided<br/>by the user"]
    A3 -- No --> A5["Automatic processing of the data<br/>and decision on the next actions"]
    A4 --> A6["Send the decisions<br/>to the Firebase cloud"]
    A5 --> A6
    A6 -.-> A1
```

### ESP8266 gateway

```mermaid
flowchart TD
    E0(["Power applied to the ESP8266 board"]) --> S1
    subgraph SETUP
        S1["Connect to the Wi-Fi network"] --> S2["Connect to the Firebase cloud"]
        S2 --> S3["Configure pins D5 and D6 as outputs"]
    end
    S3 --> G1
    subgraph GF["Get_from_firebase()"]
        G1[/"Receive two values from the server:<br/>1. which plant(s) to water<br/>2. which plants are logically active"/]
        G1 --> G2["Set D6 HIGH<br/>(fire interrupt on Mega D2)"]
        G2 --> G3[/"Send both values to the<br/>ATmega2560 over UART"/]
        G3 --> G4["Set D6 LOW"]
    end
    G4 --> W["Wait 5 seconds"]
    W --> U1
    subgraph UF["Update_to_firebase()"]
        U1["Flush the UART receive buffer"] --> U2["Set D5 HIGH<br/>(fire interrupt on Mega D3)"]
        U2 --> U3["Wait until data arrives over UART"]
        U3 --> U4[/"Receive the data, split it and upload<br/>each value to its node in the database"/]
        U4 --> U5["Set D5 LOW"]
    end
    U5 --> G1
```

### Arduino Mega (ATmega2560)

```mermaid
flowchart TD
    M0(["Power applied to the controller"]) --> M1["SETUP: configure pins as<br/>outputs, inputs or interrupts"]
    M1 --> Q1{"Interrupt received:<br/>measure sensors?"}
    M1 --> Q2{"Interrupt received:<br/>actuator command?"}

    subgraph SEND["Send_esp()"]
        C0["check_connections():<br/>find which plants are physically connected"]
        C0 --> PA{"Plant A connected AND<br/>user wants its measurements?"}
        PA -- true --> MA["Measure air humidity, temperature,<br/>soil moisture and light around plant A"] --> RA["Store results in resultA"]
        PA -- false --> NA["Store −1 at resultA[0]"]
        RA --> PB
        NA --> PB
        PB{"Plant B connected AND<br/>user wants its measurements?"}
        PB -- true --> MB["Measure plant B sensors"] --> RB["Store results in resultB"]
        PB -- false --> NB["Store −1 at resultB[0]"]
        RB --> PC
        NB --> PC
        PC{"Plant C connected AND<br/>user wants its measurements?"}
        PC -- true --> MC["Measure plant C sensors"] --> RC["Store results in resultC"]
        PC -- false --> NC["Store −1 at resultC[0]"]
        RC --> J["Join all arrays into one string all_result"]
        NC --> J
        J --> TX[/"Send the string to the ESP8266 over UART"/]
    end
    Q1 -- yes --> C0

    subgraph RECV["Receive_esp_info() + Activate_Command()"]
        R1[/"Receive two values:<br/>1. which plant(s) to water<br/>2. which plants are logically active"/]
        R1 --> VA{"Water plant A?"}
        VA -- true --> OA["Open valve A"]
        VA -- false --> XA["Close valve A"]
        OA --> VB
        XA --> VB
        VB{"Water plant B?"}
        VB -- true --> OB["Open valve B"]
        VB -- false --> XB["Close valve B"]
        OB --> VC
        XB --> VC
        VC{"Water plant C?"}
        VC -- true --> OC["Open valve C"]
        VC -- false --> XC["Close valve C"]
        OC --> ANY
        XC --> ANY
        ANY{"At least one valve open?"}
        ANY -- true --> PUMP["Run the pump for 5 seconds"] --> OFF["Close all valves and the pump"]
        ANY -- false --> OFF
    end
    Q2 -- yes --> R1
```

## 5.4 State Tables for Special Variables

The Arduino code, the ESP8266 code, the application and the database all use **three special variables**, defined according to the tables below. When one of these variables reaches its destination, the algorithm decodes it using these states and knows what to do.

All three variables share the same **3-bit encoding**: bit 0 = plant A, bit 1 = plant B, bit 2 = plant C. (1 = active / water, 0 = inactive / do not water)

| Value | Plant A (bit 0) | Plant B (bit 1) | Plant C (bit 2) |
|:-:|:-:|:-:|:-:|
| 0 | 0 | 0 | 0 |
| 1 | 1 | 0 | 0 |
| 2 | 0 | 1 | 0 |
| 3 | 1 | 1 | 0 |
| 4 | 0 | 0 | 1 |
| 5 | 1 | 0 | 1 |
| 6 | 0 | 1 | 1 |
| 7 | 1 | 1 | 1 |

The table above is used for:

1. **Physically active plants** (connect/disconnect detection of each RJ-45 sensor cable). Sent from the **Arduino → application**.
2. **Logically active plants** (as selected by the user). Sent from the **application → Arduino**.
3. **Irrigation command** (which plants to water). Sent from the **application → Arduino**.

---

[← Communication protocols](04-communication-protocols.md) · [Documentation index](README.md) · [Next: Arduino Mega firmware →](06-firmware-arduino-mega.md)
