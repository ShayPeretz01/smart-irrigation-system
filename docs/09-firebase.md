# 9. Firebase Realtime Database

[← Android app](08-android-app.md) · [Documentation index](README.md) · [Next: Testing and validation →](10-testing-and-validation.md)

## 9.1 Why Firebase

The hardware and the app need a shared, always-reachable store for live readings and commands. The **Firebase Realtime Database** was chosen because:

- It is a hosted **NoSQL JSON tree** with no server code to write or maintain.
- Clients receive **push updates** as soon as a node changes, which drives the app's live dashboard and control loop.
- It has a **REST API**, so the ESP8266 can read and write nodes with plain HTTPS requests ([§4.4](04-communication-protocols.md#44-https--rest--firebase-realtime-database)).
- It has an official **Android SDK** with offline caching, so the app resynchronises automatically after losing connectivity.

## 9.2 Database Structure

The database layout (JSON, with sample values):

```json
{
  "App_variables": {
    "PlantA": { "Ground_humidity_selection": "75" },
    "PlantB": { "Ground_humidity_selection": "50" },
    "PlantC": { "Ground_humidity_selection": "62" }
  },
  "Irrigation_commands": "7",
  "PlantA": {
    "Air_Humidity": 50,
    "Ground_Humidity": 110,
    "IR": 250,
    "Temperature": 23,
    "UV": 0,
    "Visible_Light": 260
  },
  "PlantB": {
    "Air_Humidity": 70.3,
    "Ground_Humidity": 114,
    "IR": 255,
    "Temperature": 22,
    "UV": 0,
    "Visible_Light": 271
  },
  "PlantC": {
    "Air_Humidity": 68.5,
    "Ground_Humidity": 113,
    "IR": 260,
    "Temperature": 15.8,
    "UV": 0,
    "Visible_Light": 261
  },
  "active_plant_by_calculations": "7",
  "physical_connections": "7"
}
```

The same file is available at [`firebase/database-structure.example.json`](../firebase/database-structure.example.json) and can be imported into a new Firebase project.

## 9.3 Node Reference

| Node | Type | Written by | Read by | Meaning |
|---|---|---|---|---|
| `PlantA` / `PlantB` / `PlantC` | object | ESP8266 | App | Latest sensor readings for each plant. `Ground_Humidity` is the raw 10-bit ADC value; the app converts it to %. `Visible_Light = -1` means "not measured". |
| `App_variables/PlantX/Ground_humidity_selection` | string (0–100) | App | App | Target soil moisture (setpoint, %) for each plant. |
| `Irrigation_commands` | string `"0"`–`"7"` | App | ESP8266 → Arduino | Which plants to water now (bit 0 = A, bit 1 = B, bit 2 = C). |
| `active_plant_by_calculations` | string `"0"`–`"7"` | App | ESP8266 → Arduino | Which plants the user has enabled (logically active). |
| `physical_connections` | string `"0"`–`"7"` | ESP8266 (from Arduino) | App | Which sensor pods are physically plugged in. |

The 3-bit encoding is described in [§5.4](05-software-architecture.md#54-state-tables-for-special-variables).

> **Security note for anyone re-deploying this project:** the original prototype authenticated with a legacy database secret embedded in the ESP8266 firmware, for simplicity. For a real deployment, use Firebase Authentication and restrictive security rules – see [`firebase/README.md`](../firebase/README.md).

---

[← Android app](08-android-app.md) · [Documentation index](README.md) · [Next: Testing and validation →](10-testing-and-validation.md)
