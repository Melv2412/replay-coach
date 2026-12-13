# Cahier des charges : Projet n°2, Générateur d'applications d'entraînement sportif

| | |
|---|---|
| **Établissement** | ESATIC, Master 1 BIHAR |
| **Matière** | Projet Java |
| **Binôme** | M'BO Melvin Marc Emmanuel et EZIN Déric Stéphane |
| **Version** | 0.4 (correspondance avec le sujet, tests de panne, version prête à lancer, kit de démo) |
| **Date** | 13/12/2026 |
| **Documents associés** | `PRD.md` (vision produit et priorités), `PLAN_IMPLEMENTATION.md` (étapes) |

---

## 1. Présentation du projet

### 1.1 Contexte
Le sujet vient d'un recueil de 20 projets Java de l'Université Paris Sud (H. Mounier). Le recueil date d'environ 2000 : il cite Java 1.2, JMF et des sites de Sun Microsystems. Le projet n°2 demande un **générateur d'applications d'entraînement sportif** multimédia, avec des annotations dessinées sur la vidéo et un zoom synchronisé.

### 1.2 Énoncé d'origine (résumé)
- Une boîte à outils qui génère des applications d'auto-entraînement, **quel que soit le sport** (danse, athlétisme, sports nautiques, sports d'hiver, sports de balles et de ballons, sports de combat, arts martiaux, etc.).
- Des contenus multimédia : texte explicatif, images, vidéos et sons.
- Des **courbes et des points colorés en mouvement** dessinés sur les vidéos. Exemples du sujet : pour un skieur, des courbes montrent sur quelles parties du corps pousser pour un virage ; pour un nageur, des courbes ou points indiquent le mouvement des mains, des pieds et de l'eau évacuée.
- Un **zoom** sur n'importe quelle partie de la vidéo, qui continue de défiler en même temps dans la fenêtre d'origine et dans la nouvelle fenêtre.
- L'application doit être **très flexible** vis-à-vis des techniques de surimpression (faciles à modifier et à ajouter), et l'**ergonomie** est « un point crucial ».
- Les technologies citées sont **JMF** et **JDBC** (ou dbSwing).

### 1.3 Ce que nous ajoutons
1. **Une stack moderne** : JavaFX Media remplace JMF, qui n'est plus maintenu (justification au §6.3).
2. **Un service IoT optionnel** : un capteur de mouvement porté par le sportif. Ses mesures sont affichées sous forme de courbes **synchronisées avec la vidéo**. Elles complètent les « courbes colorées en mouvement » du sujet avec des données réelles. Ce service est un **microservice séparé** : l'application fonctionne entièrement sans lui.
3. **Une architecture en modules indépendants** (§7).

---

## 2. Objectifs
1. Couvrir les **3 étapes** du sujet : base, intermédiaire et avancée.
2. Montrer les notions Java du cours : programmation objet, interfaces graphiques, **threads**, **JDBC**, **réseau** (sockets UDP), entrées/sorties de fichiers.
3. Livrer une **démo convaincante** sur un sport concret : le basket, avec un tir en suspension.

---

## 3. Périmètre

| Inclus | Exclus |
|---|---|
| Application de bureau Java (éditeur et lecteur de modules) | Application mobile ou web |
| Base de données locale (SQLite) | Serveur distant, comptes utilisateurs |
| Service IoT optionnel : 1 capteur porté, 1 bouton, 1 LED | Plusieurs capteurs en même temps |
| Annotations manuelles avec interpolation | Notation automatique du geste |
| Détection de pose par IA (bonus seulement) | |

---

## 4. Besoins fonctionnels

### 4.1 Gestion des projets et du contenu (étape de base)
| ID | Besoin |
|---|---|
| BF-01 | L'utilisateur crée, ouvre, enregistre et supprime un **projet** (module d'entraînement). |
| BF-02 | Un projet contient des **sections** que l'on peut ordonner. |
| BF-03 | Une section peut contenir du **texte HTML**, des **images** (GIF, JPEG, PNG, dont les GIF animés), des **vidéos** (MP4) et des **sons** (MP3, WAV). |
| BF-04 | On ajoute les médias par **glisser-déposer** ou par un sélecteur de fichiers. |
| BF-05 | On déplace et on supprime les éléments **à la souris**. |
| BF-06 | Un **mode lecture** affiche le module comme le verra l'apprenant. |

### 4.2 Lecture et annotations (étape intermédiaire)
| ID | Besoin |
|---|---|
| BF-07 | Lecteur vidéo : lecture, pause, barre de progression, image par image (avant et arrière). |
| BF-08 | Dessin sur une **image fixe** : des points et des **courbes splines** qui passent par des points de contrôle placés à la souris. Écran `AnnotateurImageVue` : une image fixe est traitée comme une vidéo à une seule image clé (t = 0), avec les mêmes outils et la même sauvegarde. |
| BF-09 | Dessin sur une **vidéo** : l'utilisateur place l'annotation sur plusieurs **images clés**. Entre deux images clés, la position de chaque point de contrôle est **interpolée** (d'abord linéairement, puis avec un lissage en option). |
| BF-10 | Chaque annotation a une **couleur**, une **épaisseur**, une **image de début** et une **image de fin**. |
| BF-11 | **Zoom** : l'utilisateur sélectionne un rectangle sur la vidéo. Une **fenêtre de zoom** s'ouvre et affiche cette zone, **synchronisée** avec la vidéo d'origine (lecture, pause, déplacement dans le temps). Les **annotations** y sont redessinées à l'échelle du zoom. |

### 4.3 Fonctions avancées (étape avancée)
| ID | Besoin |
|---|---|
| BF-12 | Plusieurs fenêtres de zoom ouvertes en même temps, toutes synchronisées. |
| BF-13 | **Anti-aliasing** activable sur le rendu des annotations. |
| BF-14 | **Vitesse de lecture** réglable : ×0,25, ×0,5, ×1 et ×2. |
| BF-15 | **Marqueurs** : création (avec un libellé), suppression, aller au marqueur suivant ou précédent, liste cliquable. |
| BF-16 | Sauvegarde et chargement des marqueurs **sur disque** (en base, et en export JSON). |

### 4.4 Service IoT (optionnel)
Ces besoins sont assurés par le microservice `iot-service`. Ils ne sont disponibles que lorsque ce service est lancé.

| ID | Besoin |
|---|---|
| BF-17 | Recevoir **en direct** les mesures du capteur : accélération sur 3 axes et rotation sur 3 axes. |
| BF-18 | Afficher en direct l'état de la connexion (connecté ou déconnecté, nombre de mesures par seconde). |
| BF-19 | **Enregistrer** une session de mesures et l'associer à une vidéo du projet. |
| BF-20 | Afficher sous la vidéo une **courbe temporelle** des mesures. Un curseur vertical suit la position de lecture. |
| BF-21 | **Recalage** : la LED du capteur flashe au début de l'enregistrement. L'utilisateur indique l'image où le flash est visible, ce qui fixe le décalage entre le capteur et la vidéo. |
| BF-22 | Un appui sur le **bouton physique** crée un marqueur à l'instant courant (lien avec BF-15). *(bonus)* |
| BF-23 | Une valeur du capteur (par exemple la vitesse de rotation) peut s'afficher **en surimpression** sur la vidéo, sous forme de jauge ou de couleur. *(bonus)* |
| BF-24 | **Mode secours** : rejouer une session préenregistrée sans capteur branché. |

---

## 5. Besoins non fonctionnels

| ID | Besoin |
|---|---|
| BNF-01 | **Ergonomie** (exigence forte du sujet) : interface claire, actions principales à la souris, retour visuel immédiat. |
| BNF-02 | **Extensibilité** (exigence forte du sujet) : un nouveau type d'annotation s'ajoute en implémentant une interface, sans modifier le moteur de rendu. |
| BNF-03 | **Performance** : 30 images par seconde au minimum pendant la lecture avec annotations. Décalage entre vidéo et zoom inférieur à 100 ms. |
| BNF-04 | **Fiabilité** : une perte du capteur, un arrêt du service IoT ou un média introuvable ne fait jamais planter l'application. L'erreur est affichée et le reste continue de fonctionner. |
| BNF-05 | **Portabilité** : Windows 10/11 en priorité, macOS et Linux si possible. |
| BNF-06 | **Maintenabilité** : code organisé en modules (voir §7), tests unitaires sur la logique (interpolation, splines, recalage, base de données). |
| BNF-07 | **Design** : interface sobre et animée (transitions entre écrans, retour visuel sur les actions). |
| BNF-08 | **Indépendance du service IoT** : l'application démarre et fonctionne à 100 % sans le service IoT. Au démarrage, elle teste sa présence (`GET /health`). Sans réponse, le panneau capteur est masqué. |
| BNF-09 | **Modularité** : chaque module a une responsabilité unique et peut être compilé et testé seul. `core` ne dépend d'aucun autre module. |
| BNF-10 | **Robustesse des données** : paquets UDP abîmés ignorés ; tampon de réception de 1 Mo pour absorber les rafales après une coupure Wi-Fi ; sessions laissées ouvertes par un arrêt brutal clôturées au redémarrage du service ; base de l'application illisible renommée (`projet2-illisible-<date>.db`) puis recréée vide, sur confirmation. |
| BNF-11 | **Délai de détection** : l'application sait que le service IoT est absent en **moins de 2,5 s dans le pire cas** (un programme accepte la connexion mais ne répond jamais : délai d'attente du client). Quand rien n'écoute sur le port, le refus est immédiat : moins de 2 s, marge comprise. |

---

## 6. Contraintes et stack technique

### 6.1 Logiciel
Entre parenthèses : ce que demande le sujet d'origine. Le sujet date d'environ 2000 : quand une technologie demandée n'existe plus ou ne convient plus, nous la remplaçons par un équivalent actuel. Chaque remplacement est signalé ici et justifié (§6.3 et §6.4).

| Élément | Choix | Pourquoi |
|---|---|---|
| Langage | **Java 21** (LTS) *(sujet : époque Java 1.2)* | Version stable et récente |
| Interface | **JavaFX 21** *(sujet : non précisé pour le projet 2, Swing/AWT à l'époque)* | Remplace Swing et Java2D. Inclut la lecture vidéo, le `Canvas` et les animations |
| Vidéo et son | **JavaFX Media** (`Media`, `MediaPlayer`, `MediaView`) *(sujet : JMF, Java Media Framework)* | Remplace JMF, qui est abandonné |
| Formats vidéo | **MP4 (H.264 + AAC)** *(sujet : MPEG2, MPEG4)* | Format lu par JavaFX Media. Les autres formats sont convertis avec FFmpeg |
| Plan B vidéo | **vlcj** (bibliothèque basée sur VLC) | Si nous avons besoin de plus de formats ou d'un contrôle plus fin |
| Dessin | **`Canvas` JavaFX** posé sur le `MediaView` dans un `StackPane` *(sujet : surimpression de points et de courbes, anti-aliasing)* | Dessin libre, anti-aliasing |
| Courbes | **Splines Catmull-Rom** (codées par nous) *(sujet : splines interpolantes passant par des points de contrôle)* | La courbe passe exactement par les points de contrôle, comme le demande le sujet |
| Texte HTML | **`WebView` JavaFX** *(sujet : document texte HTML ; classe `Bidi` de `java.text` citée en bibliographie)* | Affiche le texte explicatif au format HTML |
| Base de données | **SQLite** + **JDBC** (`org.xerial:sqlite-jdbc`) *(sujet : JDBC ou dbSwing)* | Le sujet demande JDBC. SQLite ne demande aucun serveur |
| JSON | **Jackson** *(sujet : non précisé)* | Export et import des projets, des annotations et des marqueurs |
| Build | **Maven** + plugin `javafx-maven-plugin` *(sujet : non précisé)* | |
| Tests | **JUnit 5** *(sujet : non précisé)* | |
| Versionnement | **Git** + GitHub *(sujet : non précisé)* | |
| Service IoT, serveur | **`com.sun.net.httpserver`** (JDK) + **Server-Sent Events** | Inclus dans Java : aucune dépendance à télécharger, tout est testable de bout en bout *(ajout : absent du sujet)* |
| Service IoT, client | **`java.net.http.HttpClient`** (JDK) | Inclus dans Java, gère REST et la lecture du flux SSE ligne par ligne *(ajout : absent du sujet)* |

> **Hypothèses techniques :**
> - ✅ **Vérifiée le 07/12/2026** (prototype `ZoomPrototypeApp`, vidéo MP4 1280 × 720) : **un seul `MediaPlayer` alimente plusieurs `MediaView`**, et `MediaView.setViewport()` sert à zoomer. La vue principale et les zooms affichent le même instant : la synchronisation est assurée par construction, le plan B (un lecteur par fenêtre, recalé) est abandonné.
> - ⚠️ **Non testée** : le PDF cite MPEG2. À notre connaissance, JavaFX ne le lit pas : ces vidéos seraient converties en MP4 H.264 (FFmpeg) avant import.

### 6.2 Matériel IoT
*(Ajout : le sujet ne prévoit aucun matériel.)*

| Élément | Rôle |
|---|---|
| **ESP32** (carte de développement) | Microcontrôleur avec Wi-Fi intégré, donc pas de câble : le sportif bouge |
| **MPU6050** (module I2C) | Accéléromètre et gyroscope sur 3 axes |
| **LED** + résistance de 220 Ω | Flash de recalage visible à la caméra |
| **Bouton poussoir** | Pose un marqueur |
| **Batterie** (powerbank USB ou LiPo) | Alimentation pendant le mouvement |
| **Bracelet ou scratch** | Fixe le capteur au poignet ou à l'avant-bras |

Le firmware est écrit en **C++ Arduino** (Arduino IDE ou PlatformIO), avec la bibliothèque MPU6050 d'Adafruit ou d'Electronic Cats.

### 6.3 Pourquoi JavaFX Media à la place de JMF
Le sujet impose **JMF** (Java Media Framework). Le besoin derrière cette exigence (lire, contrôler et annoter de la vidéo et du son en Java) est entièrement couvert, mais avec **JavaFX Media** :

| Critère | JMF *(sujet)* | JavaFX Media *(notre choix)* |
|---|---|---|
| Maintenance | Abandonné, dernière version (2.1.1e) au début des années 2000 | Maintenu avec OpenJFX |
| Formats | Anciens formats, pas de H.264 | MP4 H.264 + AAC, le format des caméras et téléphones actuels |
| Intégration à l'interface | AWT/Swing | Composant JavaFX : calque de dessin, recadrage (zoom), animations |
| Compatibilité Java 21 | Non garantie | Oui |

**Conséquence :** les exigences du sujet sur la vidéo (lecture, surimpression, zoom synchronisé, vitesses, marqueurs) restent inchangées. Seule la technologie change.

> ⚠️ Les informations sur l'historique de JMF viennent de nos connaissances générales : nous n'avons pas de source officielle sous la main.

### 6.4 Correspondance avec le sujet

| Exigence du sujet | Réalisation | Écart et justification |
|---|---|---|
| Générateur d'applications, boîte à outils, quelle que soit l'activité | Éditeur de modules, champ « sport » par projet | Aucun. Le basket est seulement l'exemple de démo. |
| Texte HTML | `WebView` JavaFX | Aucun |
| Images GIF, JPEG | `Image` JavaFX (GIF, JPEG, PNG) | Aucun |
| Vidéos MPEG2, MPEG4 | MP4 (H.264 + AAC) | MPEG-4 oui (conteneur MP4). **MPEG-2 non supporté** : conversion en MP4 (FFmpeg) prévue. |
| Sons (format non précisé dans le sujet) | MP3, WAV | Aucun |
| Génération à la souris : texte, images fixes ou animées, son | Glisser-déposer et sélecteur de fichiers (`EcranEditeur`) | Aucun |
| Surimpression de points et courbes sur image fixe, splines interpolantes passant par des points de contrôle | `AnnotateurImageVue`, `SplineCatmullRom` | Aucun |
| Surimpression sur vidéo, interpolation à partir d'images fixes | Images clés et `Interpolateur` | Aucun |
| Zoom : séquence initiale et séquence zoomée défilant en parallèle | `MediaView.setViewport` sur un seul `MediaPlayer` (vérifié le 07/12/2026) | Aucun |
| Plusieurs zooms simultanés | Une fenêtre de zoom par rectangle | Aucun |
| Anti-aliasing | Case à cocher, rendu lissé du calque | Aucun |
| Plusieurs vitesses de défilement | ×0,25, ×0,5, ×1, ×2 | Aucun |
| Marquage d'une image, saut à la marque, création, suppression, suivant/précédent, écriture et lecture disque | `Marqueur`, base SQLite, export JSON | Aucun |
| Surimpressions faciles à modifier et à ajouter | Interface `Annotation` et registre de rendus (`Rendus`) | Démontré par deux types (courbe, points). Un troisième type reste à ajouter pour le prouver. |
| Ergonomie « point crucial » | Actions à la souris, retours visuels | Partiel : la recette à l'écran reste à faire (§15) |
| **JMF** (vidéo et son) | **JavaFX Media** | **Écart assumé** : justifié au §6.3 |
| **JDBC** (ou dbSwing) | JDBC avec SQLite | Aucun |
| Classe `Bidi` (bibliographie) | Non utilisée | Simple référence, pas une exigence |

---

## 7. Architecture

### 7.1 Principe : des modules indépendants
Le projet est un **projet Maven multi-modules**. Chaque module a une seule responsabilité. Le service IoT est en plus un **processus séparé** (microservice) : l'application ne dépend pas de lui pour fonctionner.

| Module | Rôle | Dépend de |
|---|---|---|
| `core` | Modèle (Projet, Section, Media, Annotation, Marqueur) et logique (splines, interpolation, marqueurs). Sans interface ni base de données | rien |
| `persistence` | Base SQLite via JDBC (DAO), export/import JSON | `core` |
| `iot-client` | Client du service IoT : test de présence, commandes REST, flux en direct (SSE) | rien (Jackson seulement) |
| `app` | Interface JavaFX : éditeur, lecteur, zoom, annotations, panneau capteur | `core`, `persistence`, `iot-client` |
| `iot-service` | **Microservice** : réception UDP du capteur, filtrage, sessions, API REST + flux SSE, rejeu, sa propre base SQLite | rien (processus séparé) |
| `firmware` | Code ESP32 (hors Maven) | — |

**Règle :** `app` ne connaît le service IoT qu'à travers `iot-client`. Si le service ne répond pas, `iot-client` renvoie « indisponible » et l'application masque le panneau capteur.

### 7.2 Vue d'ensemble

```
┌──────────────────── Application (processus 1) ───────────────────┐
│  app  ──►  core                                                   │
│   │   ──►  persistence ──► SQLite (projets, annotations, marqueurs)│
│   └───►  iot-client                                               │
└────────────────┬─────────────────────────────────────────────────┘
                 │ HTTP REST + flux SSE (localhost:7070)
                 │ (optionnel : si absent, l'app continue sans)
┌────────────────┴──────────── iot-service (processus 2) ──────────┐
│  API HTTP + SSE ◄── sessions, filtrage ◄── récepteur UDP          │
│                    SQLite (sessions, mesures)                     │
└────────────────────────────────────┬─────────────────────────────┘
                                     │ UDP (Wi-Fi local, port 4210)
                           ┌─────────┴─────────┐
                           │ ESP32 + MPU6050   │
                           │ LED, bouton       │
                           └───────────────────┘
```

### 7.3 Threads
**Dans l'application :**
- **Thread JavaFX** : interface et rendu des annotations, avec `AnimationTimer` synchronisé sur `MediaPlayer.getCurrentTime()`.
- **Thread du flux en direct** (géré par `HttpClient`) : il lit le flux SSE et place les mesures dans une `ConcurrentLinkedQueue`. L'interface les lit à chaque image. Aucun accès direct aux composants graphiques depuis ce thread (`Platform.runLater` si besoin).
- **Thread d'accès à la base** : les écritures lourdes ne bloquent pas l'interface.

**Dans le service IoT :**
- **Thread récepteur UDP** : il écoute le port 4210 en continu.
- **Thread d'écriture** : il enregistre les mesures en base par lots.
- **Threads du serveur HTTP** : ils répondent aux requêtes REST ; chaque client du flux SSE garde sa connexion ouverte.
- **Thread de rejeu** (mode secours) : il renvoie une session enregistrée à vitesse réelle.

### 7.4 Point d'extension : les annotations
```java
public interface Annotation {
    String getType();
    void draw(GraphicsContext gc, Duration t);   // dessine l'état à l'instant t
    boolean isVisibleAt(Duration t);
    void addKeyframe(Duration t, List<Point2D> controlPoints);
}
```
Pour ajouter un nouveau type (flèche, angle, zone), il suffit d'implémenter cette interface. Le reste du code ne change pas (exigence BNF-02).

> Dans `core`, la logique de calcul (positions interpolées) est séparée du dessin, pour rester testable sans interface graphique.

---

## 8. Protocoles IoT

### 8.1 Transport
- **UDP**, port **4210** (modifiable dans la configuration).
- L'ESP32 se connecte au même réseau Wi-Fi que le PC. Il peut aussi créer son propre point d'accès, ce qui sert de solution de secours pour la démo.
- Mesures envoyées à **100 Hz** (une toutes les 10 ms).

### 8.2 Messages (texte, une ligne par paquet)
| Type | Format | Exemple |
|---|---|---|
| Mesure | `M;t_ms;ax;ay;az;gx;gy;gz` | `M;15230;0.12;-9.71;0.33;12.5;-210.4;3.1` |
| Bouton | `B;t_ms` | `B;16010` |
| Flash LED | `F;t_ms` | `F;15000` |
| État | `S;wifi_rssi;batterie_%` | `S;-61;84` |

- `t_ms` : millisecondes écoulées depuis le démarrage de l'ESP32.
- Accélérations en m/s², vitesses de rotation en °/s.

### 8.3 Synchronisation capteur / vidéo
1. On lance l'enregistrement de la vidéo, puis la session capteur.
2. L'ESP32 fait flasher la LED et envoie `F;t_flash`.
3. Dans l'application, l'utilisateur va sur l'image de la vidéo où le flash est visible, à l'instant `v_flash`.
4. Décalage = `v_flash − t_flash`. Chaque mesure est alors placée à l'instant `t_mesure + décalage` sur la ligne de temps de la vidéo.

### 8.4 API du service IoT (application → service)
Le service écoute sur `http://localhost:7070` (modifiable dans la configuration).

| Méthode | Route | Rôle |
|---|---|---|
| `GET` | `/health` | Présence du service et état du capteur (connecté, fréquence, batterie) |
| `POST` | `/sessions/start` | Démarre l'enregistrement d'une session, renvoie son identifiant |
| `POST` | `/sessions/{id}/stop` | Arrête la session |
| `GET` | `/sessions` | Liste des sessions enregistrées |
| `GET` | `/sessions/{id}/mesures` | Mesures d'une session (JSON) |
| `POST` | `/sessions/{id}/replay` | Rejoue une session sur le flux en direct (mode secours) |
| `GET` | `/sessions/{id}` | Résumé d'une session |
| `GET` | `/live` | Flux en direct (Server-Sent Events) : mesures, appuis bouton, flash LED, état |

Exemple de ligne du flux SSE (`data: ` suivi d'un objet JSON) :
```json
{ "type": "M", "t": 15230, "ax": 0.12, "ay": -9.71, "az": 0.33, "gx": 12.5, "gy": -210.4, "gz": 3.1 }
```

**Pourquoi SSE plutôt que WebSocket ?** Le flux ne va que du service vers l'application (les commandes passent par REST). SSE suffit, il fonctionne avec le serveur HTTP inclus dans le JDK, et le client se lit ligne par ligne avec `HttpClient`. Aucune bibliothèque supplémentaire n'est nécessaire.

---

## 9. Modèle de données (SQLite)
Chaque processus a **sa propre base** : un microservice possède ses données.

### 9.1 Base de l'application (`persistence`)
```
projet       (id, nom, sport, description, cree_le, modifie_le)
section      (id, projet_id, ordre, titre, contenu_html)
media        (id, section_id, type[IMAGE|VIDEO|AUDIO], chemin, duree_ms)
annotation   (id, media_id, type, couleur, epaisseur, debut_ms, fin_ms)
image_cle    (id, annotation_id, temps_ms, points_json)
marqueur     (id, media_id, temps_ms, libelle, source[MANUEL|BOUTON])
lien_capteur (media_id, session_id, decalage_ms)
```
- `points_json` contient la liste des points de contrôle à cet instant, par exemple `[[x,y],[x,y],...]`, en coordonnées relatives de 0 à 1 pour ne pas dépendre de la taille de la fenêtre.
- `lien_capteur` ne stocke que l'**identifiant** de la session du service IoT et le décalage de recalage. Les mesures restent dans le service.
- Les fichiers médias restent sur le disque. La base ne stocke que leur chemin.

### 9.2 Base du service IoT (`iot-service`)
```
session (id, debut, fin, frequence_hz, t_flash_ms)
mesure  (session_id, t_ms, ax, ay, az, gx, gy, gz)
evenement (session_id, t_ms, type[BOUTON|FLASH])
```

---

## 10. Écrans principaux
1. **Accueil** : liste des projets, création et ouverture.
2. **Éditeur de projet** : sections à gauche, contenu au centre, propriétés à droite.
3. **Lecteur vidéo annoté** : vidéo, calque d'annotations, barre de lecture avec les marqueurs, outils de dessin, vitesse.
4. **Fenêtre(s) de zoom** : zone zoomée, synchronisée.
5. **Panneau capteur** : état de la connexion, courbes en direct ou enregistrées, recalage.
6. **Mode apprenant** : lecture du module sans les outils d'édition.

---

## 11. Livrables
| # | Livrable |
|---|---|
| L1 | Code source Java (dépôt Git) et build Maven |
| L2 | Firmware ESP32 (`firmware/`) et schéma de câblage (`firmware/cablage.svg`) |
| L3 | Ce cahier des charges et le PRD |
| L4 | Manuel d'utilisation court (`docs/MANUEL_UTILISATION.md`) |
| L5 | Kit de démo (`demo/`) : vidéos « Tir en suspension » et « Dribble », 4 images du tir, 2 sessions capteur, générateur des médias |
| L6 | Support de présentation |
| L7 | Version prête à lancer (`dist/`) : `projet2-app.jar`, `projet2-iot-service.jar`, fichiers `.bat` et `README.md`. Reconstruite par `mvn -DskipTests package` |

### Organisation du dépôt
```
TP_JAVA/
├── pom.xml          POM parent (multi-modules)
├── docs/            PRD.md, CAHIER_DES_CHARGES.md, PLAN_IMPLEMENTATION.md, MANUEL_UTILISATION.md
├── core/            modèle et logique métier
├── persistence/     SQLite / JDBC, JSON
├── iot-client/      client du service IoT
├── app/             application JavaFX
├── iot-service/     microservice IoT (processus séparé)
├── firmware/        code ESP32 (Arduino / PlatformIO)
├── demo/            vidéos, images, sessions capteur et générateur de la démo
└── dist/            version prête à lancer (jars exécutables + .bat)
```

---

## 12. Planning
Le détail étape par étape (avec les critères de fin) est dans `PLAN_IMPLEMENTATION.md`.


| Phase | Contenu | Durée indicative |
|---|---|---|
| P0 | Validation par le prof, mise en place du projet Maven, **prototype du zoom synchronisé**, capteur reçu sur le PC | 1 semaine |
| P1 | Étape de base : projets, sections, médias, base SQLite | 1 à 2 semaines |
| P2 | Étape intermédiaire : splines, images clés, interpolation, zoom | 2 semaines |
| P3 | IoT : enregistrement, courbes synchronisées, recalage | en parallèle de P2 (Melvin) |
| P4 | Étape avancée : multi-zoom, vitesses, marqueurs, anti-aliasing | 1 semaine |
| P5 | Démo, tests, manuel, slides, répétition | 1 semaine |

> Les dates sont à caler sur l'échéance donnée par l'enseignant.

## 13. Répartition des rôles (proposition)
| Membre | Responsabilités |
|---|---|
| **M'BO Melvin** | Moteur d'annotations (`core` : splines, images clés, interpolation ; rendu dans `app`), service IoT (`firmware`, `iot-service`, `iot-client`), synchronisation capteur/vidéo |
| **Déric** | Modèle de données (`core`), base de données (`persistence`), lecteur vidéo et zoom synchronisé, éditeur de projet et sections (`app`), marqueurs |
| **Les deux** | Socle du projet, architecture, revues de code, démo, présentation |

---

## 14. Risques
| Risque | Probabilité | Impact | Parade |
|---|---|---|---|
| JavaFX refusé au profit de JMF | Faible | Fort | Justification du §6.3 présentée dès le début |
| Le service IoT plante pendant la démo | Moyenne | Moyen | L'application continue sans lui (BNF-08), relance du service ou mode secours |
| Le partage d'un `MediaPlayer` entre plusieurs vues ne fonctionne pas | **Levé** | Fort | Prototype validé le 07/12/2026 : le partage fonctionne, plan B inutile |
| Wi-Fi de la salle inutilisable pour la démo | Moyenne | Fort | Point d'accès sur l'ESP32 ou un téléphone, et mode secours (BF-24) |
| Bruit ou dérive du capteur | Moyenne | Moyen | Filtre (moyenne glissante), calibration au démarrage |
| Charge de travail trop forte | Moyenne | Fort | On développe dans l'ordre des priorités du PRD (M, puis S, puis C) |

---

## 15. Critères de recette
- [ ] Créer un module avec texte, image, vidéo et son, puis le relire en mode apprenant.
- [ ] Une courbe posée sur 3 images clés suit le geste pendant toute la lecture.
- [ ] Zoom ouvert : la vidéo d'origine et le zoom restent synchronisés en lecture, en pause, en déplacement et à ×0,5.
- [ ] Deux zooms ouverts en même temps restent synchronisés.
- [ ] Les marqueurs sont créés, parcourus, sauvegardés, puis retrouvés après un redémarrage.
- [ ] Les mesures du capteur s'affichent en direct à 100 Hz, sans figer l'interface.
- [ ] Après recalage, le pic de rotation du poignet tombe sur l'image du lâcher du ballon.
- [ ] Si on débranche le capteur pendant l'utilisation, l'application ne plante pas.
- [ ] Le mode secours rejoue une session enregistrée.
- [ ] Le service IoT arrêté : l'application démarre, toutes les fonctions hors capteur marchent, le panneau capteur est masqué.
- [ ] Le service IoT arrêté en pleine lecture : aucun plantage, un message « capteur indisponible » s'affiche.
- [ ] Chaque module se compile et passe ses tests seul (`mvn -pl <module> test`).

### 15.1 Tests de panne (automatisés, JUnit)
Ces tests simulent les pannes au lieu d'attendre qu'elles arrivent pendant la démo. Résultat au 08/12/2026 : **18 sur 18 au vert** (64 tests au total sur le projet).

> Les identifiants P1 à P8 désignent ici des **tests de panne du client IoT** (méthodes `p1_…` à `p8_…`), à ne pas confondre avec les phases P0 à P5 du planning (§12).

**Décompte des tests par module** (nombre de `@Test` dans le code au 08/12/2026, tous au vert) :

| Module | Tests | Dont tests de panne |
|---|---|---|
| `core` | 23 | 0 |
| `persistence` | 13 | 2 (B1, B2) |
| `iot-service` | 15 | 6 (S1 à S6) |
| `iot-client` | 10 | 8 (P1 à P8) |
| `app` | 3 | 2 (A1, A2) |
| **Total** | **64** | **18** |

⚠️ Ces 64 tests ont été exécutés avec un script de compilation qui reproduit les dépendances de chaque module, pas encore avec `mvn clean install`. Lancer cette commande sur le PC confirmera le total de façon officielle.

| Test | Panne simulée | Comportement attendu |
|---|---|---|
| P1 | Service IoT jamais lancé | `sante()` renvoie vide rapidement ; toutes les autres méthodes lèvent `IotIndisponibleException` (« le service IoT n'est pas lancé ») |
| P2 | Programme qui accepte la connexion mais ne répond jamais | Service déclaré absent en moins de 2,5 s, aucune attente infinie |
| P3 | Autre programme (page HTML) sur le port 7070 | Pas confondu avec le service IoT |
| P4 | Session inconnue, arrêt d'une session déjà arrêtée | Erreur claire, le service reste disponible |
| P5 | Service arrêté en plein flux direct | Coupure signalée à l'application en moins de 2,5 s |
| P6 | Service arrêté puis relancé | Le même client le retrouve, sans relancer l'application |
| P7 | Fermeture normale de l'écran | Pas confondue avec une panne (aucun message « service arrêté ») |
| P8 | Messages directs abîmés | Ignorés |
| S1 | Capteur qui envoie 200 paquets d'octets au hasard et des lignes tronquées | Service intact ; seules les vraies mesures sont enregistrées |
| S2 | Port UDP déjà pris (service lancé deux fois) | Message clair, arrêt propre |
| S3 | Port HTTP déjà pris | Message clair, port UDP rendu tout de suite |
| S4 | Service tué pendant un enregistrement | Session clôturée au redémarrage, mesures conservées |
| S5 | Service fermé sans arrêter la session | Session clôturée, toutes les mesures écrites |
| S6 | Routes inconnues, identifiants invalides | Codes 404 / 400, jamais de plantage |
| B1 | Fichier `projet2.db` abîmé | Erreur claire « base illisible » |
| B2 | Même cas, choix « repartir d'une base vide » | Ancien fichier renommé et conservé intact, nouvelle base vide |
| A1 | Contenu du jar de l'application | Le service IoT n'y est **pas** embarqué (indépendance réelle) |
| A2 | Application sans service IoT (rien n'écoute sur le port) | Absence détectée en moins de 2 s (refus de connexion immédiat ; le pire cas, 2,5 s, est couvert par P2) |

> Un essai complémentaire avec une rafale de 1 000 paquets envoyés d'un coup : 1 000 reçus sur 1 000. Ce cas a été corrigé grâce aux tests (tampon UDP agrandi à 1 Mo).

Restent à vérifier **à l'écran** (non automatisables sans l'interface) : capteur débranché pendant une lecture, média supprimé du disque (le code affiche « Fichier introuvable » et désactive l'annotation), retour du panneau capteur quand le service est relancé.

---

## 16. Glossaire
| Terme | Définition |
|---|---|
| **Image clé** (keyframe) | Image de la vidéo où l'utilisateur fixe la position d'une annotation |
| **Interpolation** | Calcul des positions intermédiaires entre deux images clés |
| **Spline Catmull-Rom** | Courbe lisse qui passe exactement par tous ses points de contrôle |
| **Anti-aliasing** | Lissage des bords des tracés, pour éviter l'effet « escalier » |
| **Recalage** | Alignement de l'horloge du capteur sur la ligne de temps de la vidéo |
| **IMU / MPU6050** | Centrale inertielle : accéléromètre et gyroscope |
| **UDP** | Protocole réseau sans connexion, rapide, adapté aux flux de mesures |
| **Microservice** | Programme séparé, qui rend un service précis et communique par le réseau (ici, une API HTTP) |
| **Module Maven** | Partie du code compilée séparément, avec ses propres dépendances, mais faisant partie du même projet |
| **REST / SSE** | REST : requêtes ponctuelles (démarrer une session). SSE (Server-Sent Events) : connexion HTTP qui reste ouverte et sur laquelle le service pousse une ligne par message |
