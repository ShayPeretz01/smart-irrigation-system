# Firebase Realtime Database

[← Back to project README](../README.md) · [Full database documentation](../docs/09-firebase.md)

[`database-structure.example.json`](database-structure.example.json) is the database layout used by the system, with sample values. To recreate it, create a Realtime Database in a new Firebase project and use **Import JSON** in the console.

| Node | Written by | Read by |
|---|---|---|
| `PlantA` / `PlantB` / `PlantC` → `Air_Humidity`, `Ground_Humidity` (raw ADC), `IR`, `Temperature`, `UV`, `Visible_Light` | ESP8266 | App |
| `App_variables/PlantX/Ground_humidity_selection` (target %, as a string) | App | App |
| `Irrigation_commands` (`"0"`–`"7"`) | App | ESP8266 → Mega |
| `active_plant_by_calculations` (`"0"`–`"7"`) | App | ESP8266 → Mega |
| `physical_connections` (`"0"`–`"7"`) | ESP8266 | App |

## Security

The 2021 prototype authenticated the ESP8266 with a **legacy database secret**. That secret and the original project ID are **not** included in this repository. If you redeploy:

- Prefer Firebase Authentication (e.g. a dedicated device account) over database secrets.
- Lock the database down with rules instead of leaving it open, for example:

```json
{
  "rules": {
    ".read": "auth != null",
    ".write": "auth != null"
  }
}
```
