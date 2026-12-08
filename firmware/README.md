# Firmware ESP32

Capteur porté (ESP32 + MPU6050, LED, bouton), hors Maven.

## Matériel et câblage

![Schéma de câblage](cablage.svg)

Schéma : [`cablage.svg`](cablage.svg) (s'ouvre dans un navigateur). Résumé des broches :

| Composant | Broche ESP32 |
|---|---|
| MPU6050 VCC / GND | 3V3 / GND |
| MPU6050 SDA / SCL | GPIO21 / GPIO22 |
| Bouton poussoir | GPIO4 ↔ GND (pull-up interne) |
| LED | GPIO2 (LED intégrée sur beaucoup de cartes) ou LED + 220 Ω |

## Installation
1. Arduino IDE : installer le paquet de cartes **esp32** (Espressif) et la bibliothèque **Adafruit MPU6050**.
2. Copier `esp32-capteur/secrets.example.h` en `esp32-capteur/secrets.h` et y mettre le Wi-Fi.
3. Carte « ESP32 Dev Module », téléverser `esp32-capteur/esp32-capteur.ino`.
4. Moniteur série à 115200 bauds : l'ESP32 affiche son IP et l'adresse de diffusion.

## Utilisation
| Action | Effet |
|---|---|
| Démarrage | flash de la LED |
| Appui court sur le bouton | message `B` : devient un marqueur dans la vidéo (« Boutons → marqueurs ») |
| Appui long (0,8 s) | flash de la LED + message `F` : sert au **recalage** capteur / vidéo |
| LED qui clignote vite en continu | MPU6050 introuvable : vérifier SDA / SCL |

**Pendant le tournage :** lancer l'enregistrement de la session dans l'application, lancer la caméra,
puis faire un **appui long** en gardant la LED **dans le champ de la caméra**.

## Réseau
- Le PC et l'ESP32 doivent être sur le **même réseau**. Les messages sont diffusés à tout le réseau
  local (broadcast), il n'y a donc pas d'IP à configurer.
- **Secours :** si le Wi-Fi de `secrets.h` est introuvable en 15 s, l'ESP32 crée son propre réseau
  `Projet2-Capteur` (mot de passe dans `secrets.h`). Connecter le PC à ce réseau.
- **Windows :** au premier lancement du service IoT, autoriser Java dans le pare-feu (réseau privé),
  sinon les paquets UDP du port 4210 sont bloqués.

## Sans matériel
Lancer le service IoT (`IotServiceMain`), puis `SimulateurCapteur` (module `iot-service`) :
il envoie exactement les mêmes messages que l'ESP32, avec un flash toutes les 10 s.

## Vérifications faites
- Compilé avec g++ (`-Wall -Wextra`, aucun avertissement) contre des imitations des bibliothèques Arduino :
  la syntaxe et les types sont vérifiés.
- ⚠️ Pas encore compilé dans Arduino IDE ni testé sur une vraie carte.
