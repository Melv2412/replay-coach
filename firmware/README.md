# Firmware ESP32

Code du capteur porté (ESP32 + MPU6050, LED, bouton), hors Maven.

## Mise en route
1. Arduino IDE : installer le paquet de cartes **esp32** (Espressif) et la bibliothèque **Adafruit MPU6050**.
2. Copier `esp32-capteur/secrets.example.h` en `esp32-capteur/secrets.h` et y mettre le Wi-Fi.
   Le PC et l'ESP32 doivent être sur le **même réseau**.
3. Carte « ESP32 Dev Module », téléverser `esp32-capteur/esp32-capteur.ino`.
4. Sur le PC, lancer `RecepteurUdpPrototype` (module `iot-service`).

Câblage et protocole : en tête de `esp32-capteur.ino` et `docs/CAHIER_DES_CHARGES.md` §8.

## Sans matériel
Lancer `RecepteurUdpPrototype`, puis `SimulateurCapteur` (module `iot-service`) :
le simulateur envoie exactement les mêmes messages que l'ESP32.

> ⚠️ Ce firmware n'a pas encore été compilé ni testé sur une vraie carte.
