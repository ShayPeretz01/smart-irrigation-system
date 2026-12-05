/*
 * ============================================================================
 *  Smart Irrigation System – Arduino Mega 2560 firmware
 * ============================================================================
 *
 *  Role
 *  ----
 *  Real-time controller of the system. It is a SLAVE of the ESP8266 Wi-Fi
 *  gateway, which drives it through two interrupt lines and UART0:
 *
 *    ESP GPIO14 (D5) -> Mega D3, rising edge: "measure and send sensor data"
 *                       -> Send_esp(): read every connected, enabled sensor
 *                          pod and send one CSV line over UART.
 *    ESP GPIO12 (D6) -> Mega D2, rising edge: "a new command is coming"
 *                       -> Receive_esp_info(): read 2 bytes (irrigation
 *                          command + enabled plants) and drive the valves/pump.
 *
 *  Each plant has a detachable sensor pod on an RJ-45 cable:
 *    - DFRobot SEN0193 capacitive soil-moisture sensor -> A13 / A14 / A15
 *    - Adafruit DHT22 air temperature + humidity        -> D31 / D33 / D35
 *    - Seeed Grove SI1145 visible / IR / UV light       -> shared I2C bus,
 *      supply switched from D23 / D25 / D27. All three SI1145s share the
 *      fixed address 0x60, so only one is powered at a time; the others are
 *      held in OFF mode (supply pin = high impedance).
 *
 *  Relay outputs (active-LOW), matching the master schematic:
 *    D46 -> Relay 1 IN1 -> pump        D44 -> Relay 1 IN2 -> valve A
 *    D42 -> Relay 2 IN1 -> valve B     D40 -> Relay 2 IN2 -> valve C
 *
 *  3-bit plant masks shared with the ESP8266, Firebase and the Android app:
 *    bit 0 = plant A, bit 1 = plant B, bit 2 = plant C  (ASCII '0'..'7')
 *
 *  UART frame sent to the ESP8266 (9600 bps, 8N1, terminated by CR/LF):
 *    "<physical>,A0,A1,A2,A3,A4,A5,B0,...,B5,C0,...,C5,"
 *    per plant: [0] visible, [1] IR, [2] UV index, [3] air humidity (%),
 *               [4] temperature (°C), [5] soil moisture (raw 10-bit ADC)
 *    [0] == -1 means "plant not measured" (pod unplugged or disabled).
 *
 *  Authors: Shay Peretz & Ofir Brener – Practical Engineer final project,
 *           Electrical & Electronics Engineering, 2020–2021.
 *  See firmware/README.md for the changes made to the original sketch.
 * ============================================================================
 */

#include <Wire.h>     // I2C bus (used by the SI114X library)
#include "DHT.h"      // Adafruit DHT sensor library
#include "SI114X.h"   // Seeed Grove Sunlight Sensor (SI1145) library

// ---------------------------------------------------------------------------
// Pin assignment
// ---------------------------------------------------------------------------
const uint8_t PIN_PUMP    = 46;   // Relay 1, IN1
const uint8_t PIN_VALVE_A = 44;   // Relay 1, IN2
const uint8_t PIN_VALVE_B = 42;   // Relay 2, IN1
const uint8_t PIN_VALVE_C = 40;   // Relay 2, IN2

const uint8_t PIN_IRQ_COMMAND_READY = 2;   // from ESP GPIO12: command is coming
const uint8_t PIN_IRQ_SEND_DATA     = 3;   // from ESP GPIO14: send sensor data

const uint8_t pins_lightsensors[3] = {23, 25, 27};  // SI1145 supply pins (A, B, C)
const uint8_t analog_sensors[3]    = {A13, A14, A15}; // SEN0193 outputs (A, B, C)

// Relay inputs are active-LOW
#define RELAY_ON  LOW
#define RELAY_OFF HIGH

const unsigned long PUMP_RUN_TIME_MS = 5000;   // length of one irrigation pulse

// A soil reading at or below this value means the pod is unplugged: the
// 10 kOhm pull-down on each analog input then holds the line at ~0 V.
const int CONNECTION_THRESHOLD = 20;

// ---------------------------------------------------------------------------
// Global state
// ---------------------------------------------------------------------------
char state_of_valves = '0';                 // irrigation command from the ESP ('0'..'7')
char active_plant_by_calculations = '0';    // plants enabled by the user ('0'..'7')

SI114X light_sensors = SI114X();            // one driver object, used for all three SI1145s

#define DHTTYPE DHT22
DHT humidity_and_temperature_SensorA(31, DHTTYPE);
DHT humidity_and_temperature_SensorB(33, DHTTYPE);
DHT humidity_and_temperature_SensorC(35, DHTTYPE);

// Measurement results per plant – layout described in the header above.
float resultA[6];
float resultB[6];
float resultC[6];

// Set by the interrupt service routines, handled in loop().
volatile bool send_esp_flag = false;
volatile bool received_esp_flag = false;

// ---------------------------------------------------------------------------
// Function prototypes
// ---------------------------------------------------------------------------
void SetUp_Sensors();
void Request_from_esp();
void Receive_esp_flag();
void Receive_esp_info();
void Activate_Command();
void Send_esp();
void Get_Sunlight_sensors(int plant);
void GetA();
void GetB();
void GetC();
int  check_connections();
bool check_single_connection(int num_plant);

// ---------------------------------------------------------------------------
// setup(): runs once after power-up or reset.
// ---------------------------------------------------------------------------
void setup()
{
  SetUp_Sensors();

  // Relay outputs – everything OFF.
  pinMode(PIN_PUMP, OUTPUT);
  pinMode(PIN_VALVE_A, OUTPUT);
  pinMode(PIN_VALVE_B, OUTPUT);
  pinMode(PIN_VALVE_C, OUTPUT);
  digitalWrite(PIN_PUMP, RELAY_OFF);
  digitalWrite(PIN_VALVE_A, RELAY_OFF);
  digitalWrite(PIN_VALVE_B, RELAY_OFF);
  digitalWrite(PIN_VALVE_C, RELAY_OFF);

  // Interrupt lines from the ESP8266.
  pinMode(PIN_IRQ_COMMAND_READY, INPUT);
  attachInterrupt(digitalPinToInterrupt(PIN_IRQ_COMMAND_READY), Receive_esp_flag, RISING);
  pinMode(PIN_IRQ_SEND_DATA, INPUT);
  attachInterrupt(digitalPinToInterrupt(PIN_IRQ_SEND_DATA), Request_from_esp, RISING);
}

// ---------------------------------------------------------------------------
// loop(): services the ESP requests. The ISRs only set flags; the slow work
// (sensor reads, UART, delays) runs here, outside interrupt context.
// ---------------------------------------------------------------------------
void loop()
{
  if (send_esp_flag)
  {
    send_esp_flag = false;
    Send_esp();
  }
  if (received_esp_flag)
  {
    received_esp_flag = false;
    Receive_esp_info();
  }
}

// ISR on D3: the ESP asks for a measurement.
void Request_from_esp()
{
  send_esp_flag = true;
}

// ISR on D2: the ESP is about to send a command.
void Receive_esp_flag()
{
  received_esp_flag = true;
}

// ---------------------------------------------------------------------------
// SetUp_Sensors(): UART and sensor initialisation.
// ---------------------------------------------------------------------------
void SetUp_Sensors()
{
  Serial.begin(9600);  // UART0 to the ESP8266

  // All light sensors start in OFF mode (supply pins high impedance).
  for (uint8_t i = 0; i < 3; i++)
  {
    pinMode(pins_lightsensors[i], INPUT);
  }

  humidity_and_temperature_SensorA.begin();
  humidity_and_temperature_SensorB.begin();
  humidity_and_temperature_SensorC.begin();
}

// ---------------------------------------------------------------------------
// Get_Sunlight_sensors(): reads the SI1145 of one plant (1 = A, 2 = B, 3 = C).
// Powers only the requested sensor, reads it, then returns it to OFF mode.
// ---------------------------------------------------------------------------
void Get_Sunlight_sensors(int plant)
{
  float *result;
  switch (plant)
  {
    case 1:  result = resultA; break;
    case 2:  result = resultB; break;
    case 3:  result = resultC; break;
    default: return;
  }
  const uint8_t supply_pin = pins_lightsensors[plant - 1];

  pinMode(supply_pin, OUTPUT);
  digitalWrite(supply_pin, HIGH);          // power up this sensor only
  delay(1000);                             // start-up time

  if (check_single_connection(plant))
  {
    while (!light_sensors.Begin())         // wait for PART_ID = 0x45 and initialise
    {
      delay(100);
    }
    result[0] = light_sensors.ReadVisible();
    result[1] = light_sensors.ReadIR();
    result[2] = light_sensors.ReadUV() / 100.0;   // library returns UV index x 100
  }

  pinMode(supply_pin, INPUT);              // high impedance -> back to OFF mode
  delay(1000);
}

// ---------------------------------------------------------------------------
// GetA() / GetB() / GetC(): read all sensors of one plant.
// ---------------------------------------------------------------------------
void GetA()
{
  Get_Sunlight_sensors(1);                                           // [0..2] light
  resultA[3] = humidity_and_temperature_SensorA.readHumidity();     // [3] air humidity (%)
  resultA[4] = humidity_and_temperature_SensorA.readTemperature();  // [4] temperature (°C)
  resultA[5] = (float)analogRead(analog_sensors[0]);                // [5] soil moisture (raw)
}

void GetB()
{
  Get_Sunlight_sensors(2);
  resultB[3] = humidity_and_temperature_SensorB.readHumidity();
  resultB[4] = humidity_and_temperature_SensorB.readTemperature();
  resultB[5] = (float)analogRead(analog_sensors[1]);
}

void GetC()
{
  Get_Sunlight_sensors(3);
  resultC[3] = humidity_and_temperature_SensorC.readHumidity();
  resultC[4] = humidity_and_temperature_SensorC.readTemperature();
  resultC[5] = (float)analogRead(analog_sensors[2]);
}

// ---------------------------------------------------------------------------
// Receive_esp_info(): reads the 2-byte command
//   byte 1: irrigation command ('0'..'7')
//   byte 2: plants enabled by the user ('0'..'7')
// and executes it. Any other byte count is discarded, so a partial command
// can never shift the framing of the next one.
// ---------------------------------------------------------------------------
void Receive_esp_info()
{
  delay(50);   // the ESP raises the interrupt just before transmitting
  if (Serial.available() >= 2)
  {
    state_of_valves = Serial.read();
    active_plant_by_calculations = Serial.read();
    while (Serial.available() > 0)   // drop anything unexpected
    {
      Serial.read();
    }
    Activate_Command();
  }
  else
  {
    while (Serial.available() > 0)  // incomplete command: discard it
    {
      Serial.read();
    }
  }
}

// ---------------------------------------------------------------------------
// Activate_Command(): opens the valve of every plant to be watered, runs the
// pump for one pulse if at least one valve is open, then switches all off.
// ---------------------------------------------------------------------------
void Activate_Command()
{
  const uint8_t mask = (state_of_valves >= '0' && state_of_valves <= '7') ? state_of_valves - '0' : 0;

  digitalWrite(PIN_VALVE_A, (mask & 0x01) ? RELAY_ON : RELAY_OFF);
  digitalWrite(PIN_VALVE_B, (mask & 0x02) ? RELAY_ON : RELAY_OFF);
  digitalWrite(PIN_VALVE_C, (mask & 0x04) ? RELAY_ON : RELAY_OFF);

  if (mask != 0)
  {
    digitalWrite(PIN_PUMP, RELAY_ON);
    delay(PUMP_RUN_TIME_MS);
  }

  digitalWrite(PIN_PUMP, RELAY_OFF);
  digitalWrite(PIN_VALVE_A, RELAY_OFF);
  digitalWrite(PIN_VALVE_B, RELAY_OFF);
  digitalWrite(PIN_VALVE_C, RELAY_OFF);
}

// ---------------------------------------------------------------------------
// check_connections(): which RJ-45 sensor pods are plugged in.
// Returns a 3-bit mask: A = 1, B = 2, C = 4.
// ---------------------------------------------------------------------------
int check_connections()
{
  int physical_connection = 0;
  for (uint8_t i = 0; i < 3; i++)
  {
    if (analogRead(analog_sensors[i]) > CONNECTION_THRESHOLD)
    {
      physical_connection |= (1 << i);
    }
  }
  return physical_connection;
}

// check_single_connection(): true if the pod of plant 1 (A), 2 (B) or 3 (C) is connected.
bool check_single_connection(int num_plant)
{
  if (num_plant < 1 || num_plant > 3)
  {
    return false;
  }
  return (check_connections() & (1 << (num_plant - 1))) != 0;
}

// ---------------------------------------------------------------------------
// Send_esp(): measures every plant that is both enabled by the user and
// physically connected, then sends all results to the ESP8266 as one line.
// Plants that are not measured get -1 in element [0].
// ---------------------------------------------------------------------------
void Send_esp()
{
  const int physical_check = check_connections();
  const uint8_t active = (active_plant_by_calculations >= '0' && active_plant_by_calculations <= '7')
                           ? active_plant_by_calculations - '0' : 0;
  delay(500);

  if ((active & 0x01) && (physical_check & 0x01)) GetA(); else resultA[0] = -1;
  if ((active & 0x02) && (physical_check & 0x02)) GetB(); else resultB[0] = -1;
  if ((active & 0x04) && (physical_check & 0x04)) GetC(); else resultC[0] = -1;

  String all_result = "";
  all_result += physical_check;
  all_result += ",";
  for (uint8_t i = 0; i < 6; i++) { all_result += resultA[i]; all_result += ","; }
  for (uint8_t i = 0; i < 6; i++) { all_result += resultB[i]; all_result += ","; }
  for (uint8_t i = 0; i < 6; i++) { all_result += resultC[i]; all_result += ","; }
  Serial.println(all_result);
}
