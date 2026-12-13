# PRD : Projet n°2, Générateur d'applications d'entraînement sportif

| | |
|---|---|
| **Cours** | Projet Java, Master 1 BIHAR, ESATIC |
| **Binôme** | M'BO Melvin Marc Emmanuel et EZIN Déric Stéphane |
| **Sujet d'origine** | « Projets Java, Intitulés » (H. Mounier, Université Paris Sud), projet n°2 |
| **Version** | 0.4 (correspondance avec le sujet, tests de panne, version prête à lancer, kit de démo) |
| **Date** | 13/12/2026 |
| **Nom du produit** | À définir (nom provisoire : « Projet 2 ») |

---

## 1. Résumé

Le produit est une **boîte à outils Java** qui sert à créer des applications d'auto-entraînement pour n'importe quel sport ou activité physique.

Un entraîneur assemble un module d'entraînement avec du texte explicatif, des images, des vidéos et des sons. Sur les vidéos, il dessine des **points et des courbes colorés qui bougent avec le geste**, par exemple la trajectoire d'un bras pendant un tir. Il peut **zoomer** sur une partie de la vidéo : la zone zoomée s'ouvre dans une deuxième fenêtre et défile **en même temps** que la vidéo d'origine.

Le sujet date d'environ 2000. Nous le modernisons de deux façons :
- **une stack actuelle** : Java 21 + JavaFX. Le sujet demande JMF, nous utilisons JavaFX Media à la place (justification au §9.1) ;
- **un service IoT optionnel** : un capteur de mouvement porté par le sportif (ESP32 + MPU6050) mesure le geste réel. Ses courbes s'affichent **synchronisées avec la vidéo**. Ce service est un **microservice séparé** : l'application fonctionne entièrement sans lui.

---

## 2. Problème

- Apprendre un geste sportif seul, à partir d'une vidéo, est difficile. On ne sait pas **où regarder** ni **quel mouvement** reproduire.
- Les vidéos d'entraînement classiques n'ont aucune annotation sur l'image. Pour mieux voir, il faut mettre en pause, revenir en arrière et zoomer à la main.
- Une vidéo ne mesure rien : elle ne dit ni la vitesse ni la rotation réelle du geste.

## 3. Objectifs

| # | Objectif | Comment on le vérifie |
|---|---|---|
| O1 | Créer un module d'entraînement multimédia à la souris, sans coder | Un module complet (texte + image + vidéo + son) créé en moins de 10 minutes pendant la démo |
| O2 | Annoter une vidéo avec des points et des courbes qui suivent le geste | Une courbe placée sur 3 images clés reste alignée sur le geste pendant la lecture |
| O3 | Zoomer sur une zone avec une lecture synchronisée | Fenêtre d'origine et fenêtre zoomée décalées de moins de 100 ms à l'œil |
| O4 | Afficher les mesures d'un capteur porté, synchronisées avec la vidéo | La courbe du capteur montre un pic au moment exact du geste dans la vidéo |
| O5 | Réussir la présentation devant le jury | Démo complète sans plantage, avec une solution de secours prévue |

## 4. Utilisateurs

| Profil | Ce qu'il fait | Ce qu'il attend |
|---|---|---|
| **Entraîneur / créateur** | Crée les modules : importe les médias, annote les vidéos, pose les marqueurs | Un éditeur simple et rapide, qui s'utilise à la souris |
| **Sportif / apprenant** | Consulte un module, regarde les vidéos annotées, zoome, compare ses propres mesures | Une lecture claire, des contrôles de vitesse, des repères visuels |
| **Jury (démo)** | Évalue la qualité technique et la présentation | Une démo fluide, des notions Java visibles (threads, JDBC, réseau) |

## 5. Périmètre

### Dans le périmètre
- Les 3 étapes du sujet : base, intermédiaire et avancée.
- Le service IoT (microservice optionnel) : capteur de mouvement sans fil et affichage synchronisé.
- Une architecture en **modules indépendants** (voir `CAHIER_DES_CHARGES.md` §7).
- Un sport d'exemple pour la démo : le **basket** (tir en suspension).

### Hors périmètre
- Une application mobile ou une version web.
- Des comptes utilisateurs et une connexion en ligne.
- L'analyse automatique et la notation du geste.
- La détection de pose par IA. Elle est prévue seulement en **bonus**, s'il reste du temps (voir §10).

---

## 6. Fonctionnalités et priorités

Priorités : **M** = obligatoire (Must), **S** = important (Should), **C** = bonus (Could).

### Étape de base (minimum exigé)
| ID | Fonctionnalité | Priorité |
|---|---|---|
| F1 | Créer, ouvrir et enregistrer un **projet** (un module d'entraînement) | M |
| F2 | Ajouter des **sections** contenant du texte HTML, des images (GIF, JPEG, PNG), des vidéos et des sons | M |
| F3 | Organiser le contenu **à la souris** (ajouter, déplacer, supprimer) | M |
| F4 | Lire les vidéos et les sons : lecture, pause, avance et retour dans le temps | M |

### Étape intermédiaire (réalisation satisfaisante)
| ID | Fonctionnalité | Priorité |
|---|---|---|
| F5 | Dessiner des **points** et des **courbes** (splines qui passent par des points de contrôle) sur une image fixe. *Réalisé : écran d'annotation d'image, le même que pour les vidéos.* | M |
| F6 | Annoter une vidéo : on place la courbe sur quelques **images clés**, le logiciel **interpole** entre elles | M |
| F7 | **Zoom** sur une zone choisie à la souris, avec une deuxième fenêtre **synchronisée**. La fenêtre de zoom affiche aussi les **annotations**, à la même échelle. | M |
| F8 | Choisir la couleur et l'épaisseur de chaque annotation | S |

### Étape avancée (excellente réalisation)
| ID | Fonctionnalité | Priorité |
|---|---|---|
| F9 | **Plusieurs zooms** ouverts en même temps | S |
| F10 | **Anti-aliasing** du dessin | S |
| F11 | **Vitesses de lecture** : ×0,25, ×0,5, ×1 et ×2 | S |
| F12 | **Marqueurs** : créer, supprimer, aller au suivant ou au précédent, sauvegarder et recharger | S |

### Service IoT (notre ajout, optionnel)
Ces fonctionnalités ne sont disponibles que si le service IoT est lancé. Sans lui, l'application fonctionne normalement et le panneau capteur est masqué.

| ID | Fonctionnalité | Priorité |
|---|---|---|
| F13 | Recevoir en direct les mesures du capteur (accélération et rotation) par Wi-Fi | M |
| F14 | **Enregistrer** une session de mesures et l'associer à une vidéo | M |
| F15 | Afficher la **courbe du capteur** sous la vidéo, synchronisée avec la lecture | M |
| F16 | **Recaler** le capteur et la vidéo grâce au flash de la LED, visible à l'image | S |
| F17 | **Bouton physique** sans fil qui pose un marqueur (relié à F12) | C |
| F18 | Afficher la donnée du capteur **en surimpression** sur la vidéo (jauge ou couleur) | C |

### Livraison et démo (ajout du 08/12/2026)
| ID | Fonctionnalité | Priorité |
|---|---|---|
| F19 | **Version prête à lancer** : deux jars exécutables (application, service IoT) et des fichiers `.bat` pour Windows, dans `dist/` | S |
| F20 | **Kit de démo** : 2 vidéos (tir en suspension, dribble), 4 images du tir, 2 sessions capteur et un simulateur qui remplace l'ESP32, dans `demo/` | S |

---

## 7. User stories principales

1. **En tant qu'entraîneur**, je veux glisser une vidéo dans une section pour construire mon module sans écrire de code.
   - *Acceptation :* la vidéo apparaît dans la section et se lit tout de suite.
2. **En tant qu'entraîneur**, je veux placer une courbe sur 3 images de la vidéo pour que la trajectoire suive le bras pendant toute la lecture.
   - *Acceptation :* entre deux images clés, la courbe est interpolée et reste visuellement collée au geste.
3. **En tant que sportif**, je veux zoomer sur le poignet et voir la vidéo zoomée défiler en même temps que l'originale.
   - *Acceptation :* les deux fenêtres restent synchronisées, même en pause, en avance rapide ou au ralenti.
4. **En tant que sportif**, je veux voir la courbe de rotation de mon poignet sous la vidéo de mon tir.
   - *Acceptation :* le curseur de la courbe avance avec la vidéo, et le pic de rotation tombe sur l'image du lâcher du ballon.
5. **En tant que sportif**, je veux sauter directement aux moments clés (préparation, saut, lâcher).
   - *Acceptation :* les boutons « marqueur suivant » et « marqueur précédent » positionnent la vidéo à moins d'une image près.

---

## 8. Exigences non fonctionnelles

| ID | Exigence |
|---|---|
| NF1 | **Ergonomie** : le sujet la décrit comme « un point crucial ». Toutes les actions principales doivent être faisables à la souris, en 3 clics au maximum. |
| NF2 | **Extensibilité** : on doit pouvoir ajouter un nouveau type d'annotation (flèche, angle…) sans modifier le reste du code, grâce à une interface `Annotation`. |
| NF3 | **Fluidité** : 30 images par seconde au minimum avec les annotations affichées. |
| NF4 | **Indépendance du service IoT** : l'application démarre et fonctionne à 100 % sans le service IoT. Si le service ou le capteur tombe en cours d'utilisation, l'application continue sans erreur bloquante, et retrouve le service s'il est relancé. La démo peut aussi se faire avec des mesures enregistrées à l'avance. |
| NF5 | **Portabilité** : l'application fonctionne sous Windows, avec en cible secondaire macOS et Linux. |
| NF6 | **Interface** : un design propre et animé (transitions entre écrans), sans effets décoratifs inutiles. |
| NF7 | **Modularité** : le projet est découpé en modules indépendants (`core`, `persistence`, `app`, `iot-service`, `iot-client`). La logique métier (`core`) ne dépend ni de l'interface ni de la base de données. |
| NF8 | **Robustesse** : un paquet abîmé envoyé par le capteur est ignoré ; une session interrompue par un arrêt brutal du service est clôturée au redémarrage ; une base de l'application illisible est mise de côté (renommée, jamais supprimée) au lieu d'empêcher le démarrage. Vérifié par les tests de panne (`CAHIER_DES_CHARGES.md` §15.1). |

---

## 9. Stack technique (résumé)

Entre parenthèses : ce que demande le sujet d'origine. Le sujet date d'environ 2000 : quand une technologie demandée n'existe plus ou ne convient plus, nous la remplaçons par un équivalent actuel. Chaque remplacement est signalé ici et justifié (§9.1 et §9.2).

| Couche | Choix |
|---|---|
| Langage | Java 21 (LTS) *(sujet : époque Java 1.2)* |
| Interface | JavaFX 21 *(sujet : non précisé pour le projet 2, Swing/AWT à l'époque)* |
| Vidéo et son | JavaFX Media (`MediaPlayer`, `MediaView`) *(sujet : JMF, Java Media Framework)* |
| Formats vidéo | MP4 H.264 + AAC *(sujet : MPEG2, MPEG4)* |
| Formats image | GIF, JPEG, PNG *(sujet : GIF, JPEG, etc.)* |
| Annotations | `Canvas` JavaFX posé sur la vidéo, splines Catmull-Rom *(sujet : splines interpolantes passant par des points de contrôle)* |
| Texte HTML | JavaFX `WebView` *(sujet : document texte au format HTML ; classe `Bidi` de `java.text` citée en bibliographie)* |
| Base de données | SQLite + JDBC (`sqlite-jdbc`) *(sujet : JDBC ou dbSwing)* |
| Format d'échange | JSON (Jackson) *(sujet : non précisé)* |
| Build et tests | Maven, JUnit 5 *(sujet : non précisé)* |
| IoT, matériel | ESP32 + MPU6050, bouton poussoir, LED *(ajout : absent du sujet)* |
| IoT, firmware | C++ (Arduino IDE ou PlatformIO) *(ajout : absent du sujet)* |
| IoT, communication capteur → service | UDP sur le Wi-Fi local, reçu par `DatagramSocket` *(ajout : absent du sujet)* |
| Service IoT, serveur | `com.sun.net.httpserver` du JDK (REST + flux SSE), processus séparé, base SQLite propre *(ajout : absent du sujet)* |
| Service IoT, client côté application | `java.net.http.HttpClient` du JDK (REST + flux SSE) *(ajout : absent du sujet)* |

Le détail est dans `CAHIER_DES_CHARGES.md`.

### 9.1 Pourquoi JavaFX Media plutôt que JMF
Le sujet cite **JMF** (Java Media Framework). Nous respectons le besoin (lire et manipuler de la vidéo et du son en Java), mais avec **JavaFX Media** :
- **JMF n'est plus maintenu.** À notre connaissance, sa dernière version (2.1.1e) date du début des années 2000.
- **JMF ne lit pas les formats actuels**, comme le H.264 des vidéos de téléphone ou de caméra.
- **JavaFX Media est maintenu** avec JavaFX (projet OpenJFX) et lit le MP4 en H.264 + AAC.
- **JavaFX Media s'intègre à l'interface** : la vidéo est un composant graphique comme un autre. On peut donc poser un calque de dessin dessus, la recadrer pour le zoom et l'animer, ce qui correspond exactement au besoin du sujet (surimpression et zoom).
- **JMF ne s'intègre qu'à AWT/Swing**, des bibliothèques plus anciennes.

> ⚠️ Les informations sur l'historique de JMF viennent de nos connaissances générales : nous n'avons pas de source officielle sous la main.

### 9.2 Correspondance avec le sujet
| Exigence du sujet | Réalisation | Écart et justification |
|---|---|---|
| Générateur d'applications, boîte à outils, quelle que soit l'activité | Éditeur de modules, champ « sport » par projet | Aucun. Le basket est seulement l'exemple de démo. |
| Texte HTML | `WebView` JavaFX | Aucun |
| Images GIF, JPEG | `Image` JavaFX (GIF, JPEG, PNG) | Aucun |
| Vidéos MPEG2, MPEG4 | MP4 (H.264 + AAC) | MPEG-4 oui (conteneur MP4). **MPEG-2 non supporté** : conversion en MP4 prévue. |
| Sons (format non précisé dans le sujet) | MP3, WAV | Aucun |
| Génération à la souris, insertion de texte, d'images animées et de son | Glisser-déposer et sélecteur de fichiers | Aucun |
| Surimpression de points et courbes sur image fixe (splines interpolantes) | `AnnotateurImageVue`, `SplineCatmullRom` | Aucun |
| Surimpression sur vidéo, interpolation entre images fixes | Images clés et `Interpolateur` | Aucun |
| Zoom avec séquence initiale et zoomée défilant ensemble | `MediaView.setViewport` sur un seul `MediaPlayer` | Aucun |
| Plusieurs zooms simultanés | Une fenêtre de zoom par rectangle | Aucun |
| Anti-aliasing | Case à cocher, rendu lissé du calque | Aucun |
| Plusieurs vitesses de défilement | ×0,25, ×0,5, ×1, ×2 | Aucun |
| Marqueurs : création, suppression, suivant/précédent, écriture et lecture disque | `Marqueur`, base SQLite et export JSON | Aucun |
| Surimpressions faciles à modifier et à ajouter | Interface `Annotation` et registre de rendus (`Rendus`) | Démontré par deux types (courbe, points). Un troisième type reste à ajouter pour le prouver. |
| Ergonomie « point crucial » | Actions à la souris, retours visuels | Partiel : la recette à l'écran reste à faire |
| **JMF** (vidéo et son) | **JavaFX Media** | **Écart assumé** : voir §9.1 |
| **JDBC** (ou dbSwing) | JDBC avec SQLite | Aucun |
| Classe `Bidi` (bibliographie) | Non utilisée | Simple référence, pas une exigence |

---

## 10. Bonus possible : détection de pose par IA
Si le cœur du projet et l'IoT sont terminés, on peut détecter automatiquement les articulations du sportif (poignet, coude, genou) sur chaque image. Les points et les courbes seraient alors générés **sans placement manuel**.
- **Piste 1 :** un script Python avec MediaPipe Pose produit un fichier JSON, que l'application Java lit.
- **Piste 2 :** tout en Java, avec DJL ou ONNX Runtime et un modèle MoveNet.
- ⚠️ Nous n'avons pas encore testé ces deux pistes.

---

## 11. Risques

| Risque | Impact | Parade |
|---|---|---|
| Le prof exige JMF, comme dans le sujet | Fort | Présenter la justification du §9.1 dès le début |
| JavaFX ne lit pas certains formats (MPEG2…) | Moyen | ⚠️ Non testé. Convertir les vidéos en MP4 H.264 avec FFmpeg, ou passer à vlcj |
| Un seul `MediaPlayer` ne peut pas alimenter deux vues | **Levé** | Prototype validé le 07/12/2026 : un seul lecteur alimente la vue et les zooms. Plan B (deux lecteurs recalés) inutile |
| Le Wi-Fi de la salle bloque l'UDP | Fort sur la démo | Point d'accès créé par l'ESP32 ou un téléphone, et des mesures préenregistrées en secours |
| Décalage entre l'horloge du capteur et la vidéo | Moyen | Recalage par le flash de la LED (F16) |
| Le service IoT plante pendant la démo | Moyen | L'application continue sans lui (NF4). On peut aussi relancer le service, ou utiliser des mesures préenregistrées |
| Trop de travail pour un binôme | Fort | On respecte l'ordre des priorités (M, puis S, puis C). L'IA reste un bonus |

## 12. Jalons
Le détail étape par étape est dans `PLAN_IMPLEMENTATION.md`.


| Jalon | Contenu | Date |
|---|---|---|
| J1 | Validation du sujet et de la stack par le prof, prototype du zoom synchronisé | à compléter |
| J2 | Étape de base terminée | à compléter |
| J3 | Étape intermédiaire et capteur fonctionnel (réception des mesures) | à compléter |
| J4 | Étape avancée, synchronisation capteur/vidéo, préparation de la démo | à compléter |
| J5 | Présentation | à compléter |

## 13. Questions ouvertes
- [x] JavaFX à la place de JMF : décision prise, le remplacement est présenté et justifié dans le rapport (§9.1 et §9.2). Pas de validation écrite demandée au prof.
- [ ] Quelle est la date de rendu, et quelle est la forme de la présentation (durée, slides, démo en direct) ?
- [ ] Faut-il rendre un rapport écrit en plus du code ?
