# 11. Build Log

[← Testing and validation](10-testing-and-validation.md) · [Documentation index](README.md) · [Next: Engineering challenges →](12-engineering-challenges.md)

The system was developed between **September 2020 and March 2021**, one subsystem at a time, then integrated on breadboards and finally assembled into enclosures.

## Timeline

| Period | Milestone |
|---|---|
| Sep 2020 | Soil moisture and DHT22 drivers written and tested on the Mega. |
| Sep 2020 | Shared-address problem of the three Si1145 sensors solved by power-gating; light-sensor driver written. |
| Oct 2020 | Mega → ESP8266 UART frame, ESP8266 → Firebase upload and Firebase → Mega command path working. |
| Nov 2020 | Full firmware stack running end-to-end on breadboards. |
| Nov – Dec 2020 | Plumbing: pump, three valves, T-fittings and tubing assembled and dry-run. |
| Dec 2020 – Jan 2021 | Sensor pods made detachable over RJ-45, with automatic connect/disconnect detection. |
| Mar 2021 | Bench measurements of every subsystem ([Chapter 10](10-testing-and-validation.md)); final wiring, soldering and enclosure assembly. |

## Breadboard Integration

<img src="../media/build-log/breadboard-prototype.jpg" alt="Breadboard prototype with the Mega, ESP8266 and three sensor sets" width="560"/>

The level-shifting divider between the Mega's 5 V TX and the ESP8266's 3.3 V RX was sized by hand: 3 × 270 Ω, with RX taken across the bottom two resistors, gives 5 V × 2/3 ≈ 3.33 V.

<img src="../media/build-log/uart-divider-hand-calculation.jpg" alt="Hand calculation of the 3 × 270 Ω voltage divider" width="420"/>

## Plumbing

| Valves and T-fittings | Dry run with the pump |
|:-:|:-:|
| <img src="../media/build-log/valves-and-fittings.jpg" alt="Solenoid valves and T-fittings" width="300"/> | <img src="../media/build-log/plumbing-dry-run.jpg" alt="Plumbing dry run" width="300"/> |

## Detachable Sensor Pods (RJ-45)

To make the system modular, each plant's three sensors were moved into a separate pod that plugs into the main enclosure with a standard Ethernet cable. Seven of the eight conductors are used:

![RJ-45 sensor pod pinout](../media/circuit/rj45-sensor-pod-pinout.png)

| RJ-45 pin | Wire colour | Signal |
|:-:|---|---|
| 1 | White-green | Si1145 **SDA** |
| 2 | Green | Si1145 **VDD** (switched supply from the Mega) |
| 3 | White-orange | *spare* |
| 4 | Blue | Si1145 **SCL** |
| 5 | White-blue | SEN0193 analog output |
| 6 | Orange | DHT22 **DATA** |
| 7 | White-brown | **+5 V** to SEN0193 and DHT22 |
| 8 | Brown | **GND** (all three sensors) |

| Cable soldering | Assembled pod | Three finished pods |
|:-:|:-:|:-:|
| <img src="../media/build-log/rj45-cable-soldering.jpg" alt="RJ-45 cable soldering" width="200"/> | <img src="../media/build-log/sensor-pod-assembled.jpg" alt="Assembled sensor pod" width="200"/> | <img src="../media/build-log/three-sensor-pods.jpg" alt="Three sensor pods" width="260"/> |

## Final Assembly

<img src="../media/build-log/main-box-wiring.jpg" alt="Wiring inside the main enclosure" width="560"/>

<img src="../media/photos/final-system.jpg" alt="The finished system with three plants" width="560"/>

| Second view | Sensor pod in the soil |
|:-:|:-:|
| <img src="../media/photos/system-overview-2.jpg" alt="System overview, second angle" width="360"/> | <img src="../media/photos/sensor-pod-closeup-2.jpg" alt="Sensor pod close-up" width="260"/> |

---

[← Testing and validation](10-testing-and-validation.md) · [Documentation index](README.md) · [Next: Engineering challenges →](12-engineering-challenges.md)
