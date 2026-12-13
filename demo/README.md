# Contenu de démonstration

## Vidéos réelles (annotation, zoom, IA)
Deux tirs en suspension filmés au téléphone sur un vrai terrain, convertis en MP4 H.264 1280×720 à 30 i/s
(métadonnées, dont la localisation GPS, retirées).

| Fichier | Contenu |
|---|---|
| `videos/reel-tir-suspension.mp4` | Tir en suspension, 6,6 s, joueur de face (maillot noir, à droite) |
| `videos/reel-tir-2.mp4` | Deuxième tir, même joueur |
| `images/reel-1-preparation.jpg` … `reel-4-col-de-cygne.jpg` | Les quatre phases, extraites de la vidéo (2,6 / 3,4 / 3,7 / 4,0 s) |
| `module-tir-reel.json` | Module complet prêt à importer |

**Importer le module** : écran d'accueil → **Importer** → `demo/module-tir-reel.json`. On obtient trois sections :
les phases du tir (texte + 4 images), la vidéo annotée (courbe rouge de la **jambe gauche** sur 6 images clés
placées avec l'IA puis vérifiées, marqueurs Préparation 2,6 s, Armé 3,4 s, Lâcher 3,7 s, Col de cygne 4,0 s),
et le deuxième tir.
⚠️ Les chemins des médias dans le JSON sont **absolus** (ce PC) et les `.mp4` ne sont pas versionnés :
sur un autre poste, les cartes afficheront « Fichier introuvable » tant que les vidéos ne sont pas copiées au même endroit.

**Démo IA** : ouvrir la vidéo, se placer vers 3,4 s, cliquer **Zoom** et encadrer le tireur, choisir « Jambe gauche »,
**Détecter (IA)** (confiance ≈ 0,64). Sans zoom, l'IA peut choisir un autre joueur : le modèle ne suit qu'une personne.

## Animations (démo IoT)
Animations en motion design (générées par code) et sessions capteur **synchronisées** avec elles.
Les sessions capteur simulées sont calées sur ces animations, pas sur les vidéos réelles.
⚠️ Ce sont des animations : le dire clairement au jury.

| Fichier | Contenu |
|---|---|
| `videos/tir-suspension.mp4` | Tir en suspension, 7 s, 1280×720, 30 i/s |
| `videos/dribble.mp4` | Dribble sur place, 8 s : rythme posé, puis bas et rapide à partir de 4,5 s |
| `images/1-preparation.png` … `4-col-de-cygne.png` | Positions clés du tir (pour les sections et l'annotation d'images) |
| `capteur/session-tir.txt` | Mesures du capteur au poignet pendant le tir (100 Hz) |
| `capteur/session-dribble.txt` | Mesures pendant le dribble |
| `generateur/` | Scripts Python qui ont tout produit (`python generer.py`) |

## Repères dans les vidéos
| Instant vidéo | Tir en suspension | Dribble |
|---|---|---|
| **0,50 s** | **flash de la LED** (recalage) | **flash de la LED** (recalage) |
| 1,40 s | appui bouton (préparation) | |
| 2,30 s | appui bouton + **lâcher** : pic de rotation du poignet | |
| 3,3 s | panier | |
| 4,50 s | | appui bouton (changement de rythme) |

L'horloge du capteur vaut 15 000 ms au début de la vidéo : le flash est donc à 15 500 ms.

## Démo IoT sans ESP32
1. Lancer `IotServiceMain` (module `iot-service`).
2. Lancer l'application, ouvrir un module, ajouter `videos/tir-suspension.mp4`, cliquer **Annoter**.
3. Panneau Capteur : **● Enregistrer une session**.
4. Lancer **`DemoCapteurTir`** (bouton Run, module `iot-service`, dossier `prototype`).
   Il rejoue `capteur/session-tir.txt`. Attendre « Fin du fichier » (7 s).
   Pour le dribble : `DemoCapteurDribble`.
5. **■ Arrêter**, choisir la session, **Associer à la vidéo**.
6. Placer la vidéo à **0,50 s** (« +1 image » jusqu'à voir la LED allumée), puis **Recaler sur le flash**.
7. Lecture : le pic orange passe sous le trait central **au moment du lâcher**.
8. **Boutons → marqueurs** : deux marqueurs apparaissent (préparation, lâcher).

Ou en terminal, depuis `TP_JAVA` :
```
mvn -q -pl iot-service exec:java -Dexec.mainClass=ci.esatic.projet2.iotservice.prototype.SimulateurCapteur -Dexec.args="--fichier demo/capteur/session-tir.txt"
```

## Git
Le `.gitignore` exclut les `.mp4` de `demo/` : les vidéos restent sur le PC sans être versionnées.
Elles se régénèrent avec `generateur/generer.py`.
