/*
 * ============================================================================
 *  Smart Irrigation System – ESP8266 (NodeMCU) Wi-Fi / Firebase gateway
 * ============================================================================
 *
 *  Role
 *  ----
 *  Bridges the Arduino Mega (UART, 9600 bps) and the Firebase Realtime
 *  Database (HTTPS/REST over Wi-Fi). The ESP8266 is the MASTER of the link
 *  and tells the Mega what to do by raising one of two interrupt lines:
 *
 *    D6 (GPIO12) -> Mega D2 : "a new command is coming"
 *    D5 (GPIO14) -> Mega D3 : "measure the sensors and send me the data"
 *
 *  One cycle (repeats forever):
 *    1. Get_from_firebase()  – read /Irrigation_commands and
 *                              /active_plant_by_calculations and forward both
 *                              digits to the Mega.
 *    2. wait 5 s
 *    3. Update_to_firebase() – request a measurement, parse the CSV reply and
 *                              write each value to its node:
 *                              /physical_connections
 *                              /PlantA/{Visible_Light, IR, UV, Air_Humidity,
 *                                       Temperature, Ground_Humidity}
 *                              /PlantB/... and /PlantC/...
 *
 *  Credentials have been replaced with "****" in this public version.
 *  Fill in your own Wi-Fi and Firebase values before flashing.
 *
 *  Libraries: ESP8266 Arduino core, FirebaseArduino, ArduinoJson 5.x.
 *
 *  Authors: Shay Peretz & Ofir Brener – Practical Engineer final project,
 *           Electrical & Electronics Engineering, 2020–2021.
 *  See firmware/README.md for the changes made to the original sketch.
 * ============================================================================
 */

#include <ESP8266WiFi.h>
#include <FirebaseArduino.h>
#include <ArduinoJson.h>

// ---------------------------------------------------------------------------
// Credentials – replace "****" with your own values before flashing.
// ---------------------------------------------------------------------------
#define FIREBASE_HOST "****"   // database host, e.g. "<project-id>.firebaseio.com" (no https://)
#define FIREBASE_AUTH "****"   // Firebase database secret
#define WIFI_SSID     "****"   // Wi-Fi network name
#define WIFI_PASSWORD "****"   // Wi-Fi password

// Interrupt outputs towards the Arduino Mega
const uint8_t PIN_IRQ_SEND_DATA     = D5;   // GPIO14 -> Mega D3
const uint8_t PIN_IRQ_COMMAND_READY = D6;   // GPIO12 -> Mega D2

const unsigned long CYCLE_DELAY_MS        = 5000;   // pause between command and measurement
const unsigned long REPLY_TIMEOUT_MS      = 20000;  // max wait for the Mega to start replying
const unsigned long INTER_CHAR_TIMEOUT_MS = 3000;   // max silence inside one reply

// Child nodes of each plant, in the order the Mega sends them.
const String branch[6] = {"Visible_Light", "IR", "UV", "Air_Humidity", "Temperature", "Ground_Humidity"};
// Parent node of each plant.
const String branch_plant[3] = {"PlantA/", "PlantB/", "PlantC/"};

void Get_from_firebase();
void Update_to_firebase();
bool is_plant_mask(const String &s);

// ---------------------------------------------------------------------------
// setup(): join Wi-Fi in station mode, connect to Firebase, configure pins.
// ---------------------------------------------------------------------------
void setup()
{
  Serial.begin(9600);   // UART to the Arduino Mega

  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  while (WiFi.status() != WL_CONNECTED)
  {
    delay(500);
  }

  Firebase.begin(FIREBASE_HOST, FIREBASE_AUTH);

  pinMode(PIN_IRQ_SEND_DATA, OUTPUT);
  pinMode(PIN_IRQ_COMMAND_READY, OUTPUT);
  digitalWrite(PIN_IRQ_COMMAND_READY, LOW);
  digitalWrite(PIN_IRQ_SEND_DATA, LOW);
}

void loop()
{
  Get_from_firebase();    // cloud -> Mega: irrigation command + enabled plants
  delay(CYCLE_DELAY_MS);
  Update_to_firebase();   // Mega -> cloud: sensor readings
}

// True for a single digit '0'..'7' (a valid 3-bit plant mask).
bool is_plant_mask(const String &s)
{
  return s.length() == 1 && s[0] >= '0' && s[0] <= '7';
}

// ---------------------------------------------------------------------------
// Get_from_firebase(): downloads the irrigation command and the enabled
// plants and forwards them to the Mega as exactly two bytes. If either read
// fails, nothing is sent this cycle (the Mega keeps its previous state).
// ---------------------------------------------------------------------------
void Get_from_firebase()
{
  const String irrigation = Firebase.getString("Irrigation_commands");
  const String active     = Firebase.getString("active_plant_by_calculations");
  if (!is_plant_mask(irrigation) || !is_plant_mask(active))
  {
    return;
  }

  digitalWrite(PIN_IRQ_COMMAND_READY, HIGH);   // rising edge -> interrupt on Mega D2
  Serial.print(irrigation + active);           // 2 bytes: <irrigation><active>
  digitalWrite(PIN_IRQ_COMMAND_READY, LOW);
}

// ---------------------------------------------------------------------------
// Update_to_firebase(): asks the Mega for a measurement (D5 interrupt), then
// parses the reply "<physical>,A0..A5,B0..B5,C0..C5,\r\n" and uploads each
// value. Reading stops at the line terminator or after a timeout.
// ---------------------------------------------------------------------------
void Update_to_firebase()
{
  while (Serial.read() != -1) {}               // flush stale bytes

  digitalWrite(PIN_IRQ_SEND_DATA, HIGH);       // rising edge -> interrupt on Mega D3

  // Wait for the first byte (the Mega may still be finishing a 5 s irrigation pulse).
  const unsigned long start = millis();
  while (Serial.available() == 0)
  {
    if (millis() - start > REPLY_TIMEOUT_MS)
    {
      digitalWrite(PIN_IRQ_SEND_DATA, LOW);    // no reply: give up this cycle
      return;
    }
    yield();
  }

  // First field: physical connections (single digit 0..7) followed by ','.
  const char physical = Serial.read();
  if (physical >= '0' && physical <= '7')
  {
    Firebase.setString("physical_connections", String(physical));
  }

  String received = "";
  int i = 0;   // branch index (0..5)
  int j = 0;   // plant index  (0..2)
  bool first_separator = true;
  unsigned long last_activity = millis();

  while (millis() - last_activity < INTER_CHAR_TIMEOUT_MS)
  {
    if (Serial.available() == 0)
    {
      yield();
      continue;
    }
    const char c = Serial.read();
    if (c == '\n')                    // end of frame
    {
      break;
    }
    if (c == '\r')
    {
      continue;
    }
    if (c == ',')
    {
      if (first_separator)            // the ',' that follows the physical-connections digit
      {
        first_separator = false;
      }
      else if (j < 3)
      {
        Firebase.setFloat(branch_plant[j] + branch[i], received.toFloat());
        if (++i == 6)                 // all six values of this plant uploaded
        {
          i = 0;
          j++;
        }
      }
      received = "";
    }
    else
    {
      received += c;                  // accumulate the characters of one value
    }
    last_activity = millis();         // Firebase calls are slow; restart the timeout after each step
  }

  digitalWrite(PIN_IRQ_SEND_DATA, LOW);
}
