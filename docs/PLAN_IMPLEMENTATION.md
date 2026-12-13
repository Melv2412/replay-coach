# Plan d'implémentation : Projet n°2, Générateur d'applications d'entraînement sportif

| | |
|---|---|
| **Binôme** | M'BO Melvin Marc Emmanuel et EZIN Déric Stéphane |
| **Version** | 0.3 (aligné sur PRD et cahier des charges v0.3) |
| **Date** | 08/12/2026 |
| **Documents associés** | `PRD.md`, `CAHIER_DES_CHARGES.md` |

> Les nombres de tests cités dans les résultats d'étape (15, 14…) sont les totaux **à la date de l'étape**, pas des parts du total actuel. Le décompte à jour par module est dans `CAHIER_DES_CHARGES.md` §15.1 (64 tests).

Chaque étape se termine par un critère précis (✅). On ne passe à la suivante que lorsque ce critère est atteint.

**Principe directeur :** l'application principale doit **toujours** fonctionner sans le service IoT. Les deux pistes avancent en parallèle et ne se rejoignent qu'à l'étape 11.

---

## Vue d'ensemble

| Étape | Contenu | Responsable | Statut |
|---|---|---|---|
| 0 | Cadrage (date de rendu, format de la présentation) | Les deux | ☐ |
| 1 | Socle du projet (Maven multi-modules) | Les deux | ☑ |
| 2 | Prototypes à risque (zoom synchronisé, capteur → PC) | Déric / Melvin | ☑ |
| 3 | Modèle et persistance | Déric | ☑ |
| 4 | Étape de base du sujet (éditeur, médias, lecteur) | Déric | ☑ |
| 5 | Zoom et vitesses de lecture | Déric | ☑ |
| 6 | Marqueurs | Déric | ☑ |
| 7 | Moteur d'annotations (logique) | Melvin | ☑ |
| 8 | Annotations dans l'interface | Melvin | ☑ |
| 9 | Firmware ESP32 | Melvin | ◐ code écrit, à tester sur la carte |
| 10 | Microservice `iot-service` | Melvin | ◐ testé avec le simulateur, à tester avec l'ESP32 |
| 11 | `iot-client` et intégration dans l'application | Melvin | ◐ code écrit, à valider à l'écran |
| 12 | Intégration et tests | Les deux | ◐ tests de panne et jars faits, recette à l'écran à faire |
| 13 | Démo et rendu | Les deux | ◐ kit de démo, manuel et schéma de câblage faits ; slides et répétitions à faire |
| 14 | Bonus : détection de pose par IA | Les deux | ☐ |

---

## Étape 0 : Cadrage
- Récupérer la date de rendu et le format de la présentation (durée, slides, démo en direct).
- Présenter au prof la justification JavaFX / JMF (`CAHIER_DES_CHARGES.md` §6.3).
- ✅ **Terminé quand :** les dates sont reportées dans les jalons du PRD.

## Étape 1 : Socle du projet
- Projet Maven **multi-modules** : `core`, `persistence`, `iot-client`, `app`, `iot-service`, plus le dossier `firmware/` (hors Maven).
- Java 21, JavaFX 21, JUnit 5 configurés dans le POM parent.
- Une fenêtre JavaFX de démarrage dans `app`, et un service IoT vide qui se lance seul.
- `.gitignore`, `README.md`.
- ✅ **Terminé quand :** `mvn clean install` passe et `mvn -pl app javafx:run` ouvre la fenêtre.

## Étape 2 : Prototypes à risque (avant tout le reste)
- **Prototype A (Déric) :** une vidéo MP4 dans deux `MediaView`, dont une zoomée avec `setViewport`, branchées sur **un seul** `MediaPlayer`. Si la synchronisation n'est pas bonne : plan B, un lecteur par fenêtre, recalé régulièrement sur le lecteur principal.
- **Prototype B (Melvin) :** l'ESP32 lit le MPU6050 et envoie des paquets UDP. Un petit programme Java les affiche dans la console.
  - Sans matériel : `SimulateurCapteur` (module `iot-service`) envoie exactement les mêmes messages que l'ESP32.
  - Fichiers : `iot-service/.../protocole/` (format des messages + test), `iot-service/.../prototype/` (récepteur, simulateur), `firmware/esp32-capteur/`.
- **Prototype A, fichiers :** `app/.../prototype/ZoomPrototypeApp.java` (lancer `ZoomPrototypeLauncher`).
- ✅ **Terminé quand :** les deux risques majeurs sont levés, ou leur plan B est choisi.
- **Résultat (07/12/2026) :**
  - Prototype A : un seul `MediaPlayer` alimente bien la vue principale et les fenêtres de zoom (même instant affiché dans les deux). **Plan B inutile.** Testé sur une vidéo MP4 1280 x 720.
  - Prototype B : avec le simulateur, environ 100 mesures/s reçues, aucun message invalide, gestes détectés. Reste à tester avec l'ESP32 réel.

---

## Piste Déric : le cœur de l'application (sans IoT)

### Étape 3 : Modèle et persistance
- `core` : classes `Projet`, `Section`, `Media`, `Annotation` (interface), `ImageCle`, `Marqueur`.
- `persistence` : SQLite + JDBC, DAO, création automatique des tables, export et import JSON (Jackson).
- ✅ **Terminé quand :** les tests JUnit (créer, relire, modifier, supprimer un projet) passent.
- **Résultat (07/12/2026) :** modèle dans `core/.../modele/`, base dans `persistence/` (`BaseDeDonnees`, DAO, `ProjetDepot`, `ImportExportJson`). 15 tests JUnit au vert (modèle, CRUD, chargement complet, suppression en cascade, transactions, import/export JSON).

### Étape 4 : Étape de base du sujet
- Écran **Accueil** : liste des projets, création, ouverture.
- Écran **Éditeur** : sections, glisser-déposer des médias, texte HTML (`WebView`), images, sons.
- **Lecteur vidéo** : lecture, pause, barre de progression, image par image.
- **Mode apprenant.**
- ✅ **Terminé quand :** on crée un module complet et on le relit après redémarrage.
- **Fichiers :** `app/.../navigation/` (navigation animée entre écrans), `app/.../ecrans/` (`EcranAccueil`, `EcranEditeur`, `EcranLecteur`, `EcranApprenant`), `AppContexte` et `Taches` (base + travail en arrière-plan), `style.css`. Enregistrement automatique dans `~/.projet2/projet2.db`.

### Étape 5 : Zoom et lecture
- Zoom par sélection d'un rectangle, avec une fenêtre synchronisée.
- Plusieurs zooms ouverts en même temps.
- Vitesses de lecture ×0,25, ×0,5, ×1, ×2.
- ✅ **Terminé quand :** les zooms restent synchronisés en lecture, en pause, en déplacement et au ralenti.
- **Fichiers :** zoom intégré à `LecteurAnnoteVue` (bouton « Zoom », plusieurs fenêtres, annotations affichées dans les zooms, disponible aussi en mode apprenant).

### Étape 6 : Marqueurs
- Créer (avec un libellé), supprimer, aller au suivant ou au précédent, liste cliquable.
- Sauvegarde en base et export JSON.
- ✅ **Terminé quand :** les marqueurs sont retrouvés après un redémarrage.
- **Fichiers :** marqueurs dans `LecteurAnnoteVue` (« + Marqueur ici », Renommer, Supprimer, ◀ / ▶, menu « Marqueurs », repères sur la frise), enregistrés par `SauvegardeAnnotations` (test JUnit). Navigation disponible aussi en mode apprenant.

---

## Piste Melvin : annotations + service IoT

### Étape 7 : Moteur d'annotations (dans `core`, sans interface)
- Interface `Annotation`, splines Catmull-Rom, interpolation entre images clés.
- Calcul séparé du dessin, pour pouvoir tester sans JavaFX.
- ✅ **Terminé quand :** les tests JUnit des calculs (spline, interpolation) passent.
- **Résultat (07/12/2026) :** `core/.../calcul/` : `SplineCatmullRom` (version centripète, sans boucles parasites), `Interpolateur` (modes linéaire et lissé, rééchantillonnage quand le nombre de points change). 14 tests JUnit au vert. Prototype visuel : `CourbePrototypeLauncher` (module `app`).

### Étape 8 : Annotations dans l'interface
- Calque `Canvas` posé sur la vidéo : outils point et courbe, couleur, épaisseur.
- Placement sur les images clés, rendu interpolé pendant la lecture.
- Anti-aliasing activable.
- ✅ **Terminé quand :** une courbe posée sur 3 images clés suit le geste pendant la lecture.
- **Images fixes (exigence intermédiaire du sujet) :** `AnnotateurImageVue` (une seule image clé à t = 0), même écran d'annotation que les vidéos grâce à l'interface `EditeurAnnotations`.
- **Fichiers :** `app/.../annotation/` (rendus extensibles `RenduAnnotation` + `Rendus`, calque `CalqueAnnotations`), `app/.../lecteur/` (`LecteurAnnoteVue` réutilisable, démo `LecteurAnnoteLauncher` reliée à SQLite dans `~/.projet2/projet2.db`).
- **Anti-aliasing activable :** case « Anti-aliasing » sous la vidéo. Décochée, le calque est rendu sur un brouillon puis chaque pixel est rendu opaque ou transparent (effet escalier visible).

### Étape 9 : Firmware ESP32
- Mesures à 100 Hz, envoi UDP (messages `M;`, `B;`, `F;`, `S;`).
- Flash de la LED, bouton, point d'accès Wi-Fi en secours.
- ✅ **Terminé quand :** les paquets arrivent sur le PC à la bonne fréquence.
- **Fait :** point d'accès Wi-Fi de secours (« Projet2-Capteur »), diffusion sur le réseau local, appui long = flash. Compilé avec g++ contre des imitations des bibliothèques Arduino (syntaxe OK). Reste : Arduino IDE + carte réelle.

### Étape 10 : Microservice `iot-service`
- Processus séparé, avec sa propre base SQLite.
- Thread récepteur UDP, filtrage (moyenne glissante), sessions.
- API : `GET /health`, `POST /sessions/start`, `POST /sessions/{id}/stop`, `GET /sessions`, `GET /sessions/{id}`, `GET /sessions/{id}/mesures`, `POST /sessions/{id}/replay`, flux SSE `GET /live`.
- Mode secours : rejouer une session enregistrée.
- ✅ **Terminé quand :** toute l'API se teste **sans l'application** (Postman ou `curl`).
- **Résultat (07/12/2026) :** serveur HTTP du JDK + flux SSE (pas de dépendance), filtre moyenne glissante (5 mesures), écriture en base par lots dans un thread dédié, rejeu à vitesse réelle. Tests de bout en bout (vrais paquets UDP, vraies requêtes HTTP, flux SSE) au vert ; essai réel avec le simulateur : 100 mesures/s.

### Étape 11 : `iot-client` et intégration
- Au démarrage, l'application appelle `/health`. Sans réponse : panneau capteur masqué, aucune erreur.
- Panneau capteur : état, courbes en direct, démarrer et arrêter une session, associer une session à une vidéo.
- Courbe sous la vidéo avec curseur synchronisé, **recalage par le flash**.
- Bouton physique : création de marqueur (relié à l'étape 6).
- ✅ **Terminé quand :** le pic de rotation tombe sur l'image du lâcher, **et** l'application fonctionne normalement quand le service est arrêté.
- **Fichiers :** `iot-client/` (`ClientIot`, testé contre un vrai service), `core/.../calcul/Recalage`, `core/.../modele/LienCapteur`, `persistence/.../dao/LienCapteurDao`, `app/.../capteur/` (`GraphiqueCapteur` synchronisé, `PanneauCapteur` : enregistrer, direct, associer, recaler, boutons → marqueurs, rejouer). Courbes aussi affichées en mode apprenant.

---

## Étape 12 : Intégration et tests
- Fusion des deux pistes, passage de toute la liste de recette (`CAHIER_DES_CHARGES.md` §15).
- Tests de panne : capteur débranché, service tué en pleine lecture, fichier média supprimé.
- ✅ **Terminé quand :** toutes les cases de la recette sont cochées.
- **Fait (08/12/2026) :**
  - **18 tests de panne automatisés** (`PanneClientIotTest`, `PanneServiceIotTest`, `PanneBaseTest`, `IndependanceIotTest`), détaillés dans `CAHIER_DES_CHARGES.md` §15.1. Total du projet : 64 tests au vert.
  - **Corrections apportées grâce à ces tests :** tampon UDP de 1 Mo (des paquets se perdaient lors d'une rafale) ; ports déjà pris → message clair et ressources rendues ; sessions orphelines clôturées au redémarrage du service ; base illisible relâchée puis mise de côté au lieu d'empêcher le démarrage ; panneau capteur qui recharge les sessions quand le service revient.
  - **Version prête à lancer** dans `dist/` : `projet2-app.jar` (≈ 60 Mo, JavaFX inclus), `projet2-iot-service.jar` (≈ 17 Mo, simulateur inclus), `1-lancer-service-iot.bat`, `2-simulateur-tir.bat`, `2-simulateur-dribble.bat`, `3-lancer-application.bat`. Plugin `maven-shade-plugin` ajouté aux POM pour les reconstruire.
- **Reste :** passer la recette §15 à l'écran ; tester les jars en double-clic sur le PC de la démo.

## Étape 13 : Démo et rendu
- Tourner les vidéos du module « Tir en suspension », les annoter, enregistrer une session capteur de secours.
- **Fait (08/12/2026) :** kit de démo généré en motion design dans `demo/` : `tir-suspension.mp4` (7 s, flash à 0,5 s, lâcher à 2,30 s), `dribble.mp4` (8 s), 4 images du tir, sessions capteur `session-tir.txt` et `session-dribble.txt` cohérentes avec les vidéos, générateur Python (`demo/generateur/`). Vraies vidéos du binôme à tourner si le temps le permet.
- Manuel d'utilisation court, slides.
- **Fait (08/12/2026) :** manuel `docs/MANUEL_UTILISATION.md` (rédigé à partir des libellés réels de l'interface) et schéma de câblage `firmware/cablage.svg`.
- **Deux répétitions complètes**, dont une **sans le service IoT** pour montrer l'indépendance des modules.
- ✅ **Terminé quand :** la démo passe deux fois de suite sans accroc.

## Étape 14 (bonus) : Détection de pose par IA
Seulement si tout le reste est terminé (voir `PRD.md` §10).
