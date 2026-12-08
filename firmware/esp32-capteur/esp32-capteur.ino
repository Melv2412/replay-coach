/*
 * Projet 2 - Capteur porté (ESP32 + MPU6050)
 * Prototype B (étape 2) : envoie les mesures en UDP au service IoT.
 *
 * Protocole (docs/CAHIER_DES_CHARGES.md §8.2), une ligne par paquet :
 *   M;t_ms;ax;ay;az;gx;gy;gz   mesure (m/s², °/s) à 100 Hz
 *   B;t_ms                     appui court sur le bouton
 *   F;t_ms                     flash de la LED (recalage) : au démarrage et sur appui long
 *   S;rssi;batterie            état, chaque seconde (batterie = -1 : non mesurée)
 *
 * Câblage :
 *   MPU6050 VCC -> 3V3, GND -> GND, SDA -> GPIO21, SCL -> GPIO22
 *   Bouton      GPIO4 <-> GND (résistance de pull-up interne)
 *   LED         GPIO2 (LED intégrée sur beaucoup de cartes) ou LED + 220 ohms
 *
 * Wi-Fi :
 *   1. connexion au réseau de secrets.h (le PC doit être sur le même réseau) ;
 *   2. si elle échoue en 15 s : l'ESP32 crée son PROPRE réseau « Projet2-Capteur »
 *      (mot de passe dans secrets.h) ; il suffit d'y connecter le PC. Utile en salle de démo.
 *   Les messages sont diffusés à tout le réseau local (broadcast) : pas besoin de l'IP du PC.
 *
 * Bibliothèques (Arduino IDE > Gestionnaire de bibliothèques) :
 *   "Adafruit MPU6050" (+ ses dépendances Adafruit Unified Sensor, Adafruit BusIO)
 * Carte : "ESP32 Dev Module" (paquet esp32 d'Espressif).
 */

#include <WiFi.h>
#include <WiFiUdp.h>
#include <Wire.h>
#include <Adafruit_MPU6050.h>
#include <Adafruit_Sensor.h>
#include "secrets.h"

// ---------------------------------------------------------------- configuration
const uint16_t PORT_UDP        = 4210;
const uint32_t PERIODE_MESURE  = 10;    // ms -> 100 Hz
const uint32_t PERIODE_ETAT    = 1000;  // ms
const uint32_t DUREE_APPUI_LONG = 800;  // ms
const uint32_t DUREE_FLASH     = 150;   // ms
const int PIN_BOUTON = 4;
const int PIN_LED    = 2;
const float RAD_VERS_DEG = 57.29578f;

const uint32_t DELAI_WIFI_MS = 15000;

// Adresse de diffusion du réseau local (calculée après la connexion).
IPAddress destination(255, 255, 255, 255);
bool modePointAcces = false;

Adafruit_MPU6050 mpu;
WiFiUDP udp;

uint32_t prochaineMesure = 0;
uint32_t prochainEtat = 0;
uint32_t debutAppui = 0;
bool boutonEnfonce = false;
bool appuiLongEnvoye = false;
uint32_t finFlash = 0;

// ---------------------------------------------------------------- envoi
void envoyer(const char* ligne) {
  udp.beginPacket(destination, PORT_UDP);
  udp.print(ligne);
  udp.endPacket();
}

void flash() {
  digitalWrite(PIN_LED, HIGH);
  finFlash = millis() + DUREE_FLASH;
  char ligne[32];
  snprintf(ligne, sizeof(ligne), "F;%lu", (unsigned long) millis());
  envoyer(ligne);
}

// ---------------------------------------------------------------- Wi-Fi
/** Adresse de diffusion = adresse IP avec tous les bits « hôte » à 1 (ex. 192.168.1.255). */
IPAddress diffusion(IPAddress ip, IPAddress masque) {
  IPAddress d;
  for (int i = 0; i < 4; i++) {
    d[i] = ip[i] | (uint8_t)~masque[i];
  }
  return d;
}

void connecterWifi() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  Serial.print("Connexion à ");
  Serial.print(WIFI_SSID);
  uint32_t debut = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - debut < DELAI_WIFI_MS) {
    delay(250);
    Serial.print(".");
    digitalWrite(PIN_LED, !digitalRead(PIN_LED)); // clignotement lent = connexion en cours
  }
  digitalWrite(PIN_LED, LOW);

  if (WiFi.status() == WL_CONNECTED) {
    destination = diffusion(WiFi.localIP(), WiFi.subnetMask());
    Serial.print("\nConnecté, IP : ");
    Serial.println(WiFi.localIP());
  } else {
    // Secours : l'ESP32 devient lui-même un point d'accès (adresse 192.168.4.1).
    WiFi.disconnect(true);
    WiFi.mode(WIFI_AP);
    WiFi.softAP(AP_SSID, AP_PASSWORD);
    modePointAcces = true;
    destination = IPAddress(192, 168, 4, 255);
    Serial.print("\nWi-Fi introuvable : point d'accès « ");
    Serial.print(AP_SSID);
    Serial.println(" » créé. Connecte le PC à ce réseau.");
  }
  Serial.print("Envoi UDP vers ");
  Serial.print(destination);
  Serial.print(":");
  Serial.println(PORT_UDP);
}

// ---------------------------------------------------------------- setup
void setup() {
  Serial.begin(115200);
  pinMode(PIN_BOUTON, INPUT_PULLUP);
  pinMode(PIN_LED, OUTPUT);
  digitalWrite(PIN_LED, LOW);

  if (!mpu.begin()) {
    Serial.println("MPU6050 introuvable : vérifier le câblage SDA/SCL.");
    while (true) {               // clignotement rapide = erreur capteur
      digitalWrite(PIN_LED, !digitalRead(PIN_LED));
      delay(100);
    }
  }
  mpu.setAccelerometerRange(MPU6050_RANGE_8_G);
  mpu.setGyroRange(MPU6050_RANGE_1000_DEG);
  mpu.setFilterBandwidth(MPU6050_BAND_44_HZ);

  connecterWifi();

  udp.begin(PORT_UDP);
  flash();                       // flash de recalage au démarrage
}

// ---------------------------------------------------------------- loop
void loop() {
  uint32_t maintenant = millis();

  // 1. Mesures à 100 Hz
  if ((int32_t)(maintenant - prochaineMesure) >= 0) {
    prochaineMesure += PERIODE_MESURE;
    sensors_event_t a, g, temp;
    mpu.getEvent(&a, &g, &temp);
    char ligne[96];
    snprintf(ligne, sizeof(ligne), "M;%lu;%.3f;%.3f;%.3f;%.2f;%.2f;%.2f",
             (unsigned long) maintenant,
             a.acceleration.x, a.acceleration.y, a.acceleration.z,
             g.gyro.x * RAD_VERS_DEG, g.gyro.y * RAD_VERS_DEG, g.gyro.z * RAD_VERS_DEG);
    envoyer(ligne);
  }

  // 2. Bouton : appui court -> B ; appui long -> F (flash de recalage)
  bool enfonce = digitalRead(PIN_BOUTON) == LOW;
  if (enfonce && !boutonEnfonce) {
    debutAppui = maintenant;
    appuiLongEnvoye = false;
  }
  if (enfonce && !appuiLongEnvoye && maintenant - debutAppui >= DUREE_APPUI_LONG) {
    flash();
    appuiLongEnvoye = true;
  }
  if (!enfonce && boutonEnfonce && !appuiLongEnvoye && maintenant - debutAppui > 30) { // anti-rebond 30 ms
    char ligne[32];
    snprintf(ligne, sizeof(ligne), "B;%lu", (unsigned long) debutAppui);
    envoyer(ligne);
  }
  boutonEnfonce = enfonce;

  // 3. Fin du flash
  if (finFlash != 0 && (int32_t)(maintenant - finFlash) >= 0) {
    digitalWrite(PIN_LED, LOW);
    finFlash = 0;
  }

  // 4. État chaque seconde
  if ((int32_t)(maintenant - prochainEtat) >= 0) {
    prochainEtat = maintenant + PERIODE_ETAT;
    char ligne[32];
    // En point d'accès, il n'y a pas de RSSI à mesurer : on envoie 0.
    snprintf(ligne, sizeof(ligne), "S;%d;-1", modePointAcces ? 0 : (int) WiFi.RSSI());
    envoyer(ligne);
  }
}
