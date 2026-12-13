# Manuel d'utilisation : Replay Coach (Projet n°2)

| | |
|---|---|
| **Binôme** | M'BO Melvin Marc Emmanuel et EZIN Déric Stéphane |
| **Version** | 1.0 |
| **Date** | 08/12/2026 |
| **Documents associés** | `PRD.md`, `CAHIER_DES_CHARGES.md`, `dist/README.md`, `firmware/README.md` |

Replay Coach permet à un entraîneur de construire un **module d'entraînement** (texte, images, vidéos, sons),
d'**annoter** les images et les vidéos (points, courbes, marqueurs, zoom), puis de le faire suivre au sportif
en **mode apprenant**. Un capteur de mouvement sans fil peut, en option, afficher les mesures du geste sous la vidéo.

> Les libellés entre guillemets sont ceux de l'interface.

---

## 1. Lancer l'application

**Prérequis :** Java 21 ou plus récent (voir `README.md`, section « Prérequis »).

| Je veux… | Je fais… |
|---|---|
| Utiliser l'application seule | Double-clic sur `dist\3-lancer-application.bat` |
| Utiliser aussi le capteur | D'abord `dist\1-lancer-service-iot.bat` (laisser la fenêtre ouverte), puis l'application |
| Faire la démo sans ESP32 | Service IoT, application, puis `dist\2-simulateur-tir.bat` au moment d'enregistrer |

Les données sont enregistrées automatiquement dans `%USERPROFILE%\.projet2\projet2.db`.
L'application fonctionne entièrement **sans** le service IoT : seul le panneau « Capteur » n'apparaît pas.

---

## 2. Les modules (écran d'accueil « Mes modules d'entraînement »)

| Action | Comment |
|---|---|
| Créer un module | « Nouveau module », puis remplir **Nom** (ex. : Tir en suspension), **Sport** (ex. : Basket) et **Description** |
| Ouvrir un module | Cliquer sur sa carte |
| Modifier le nom, le sport ou la description | Dans l'éditeur : « Modifier… » |
| Supprimer un module | « Supprimer » sur sa carte, puis confirmer |
| Partager un module | « Exporter » : crée un fichier `.json`. L'autre personne fait « Importer… » |

> L'export JSON contient la structure, les annotations et les marqueurs, mais pas les fichiers vidéo eux-mêmes :
> ils doivent se trouver au même endroit sur l'autre PC.

---

## 3. Construire le contenu (éditeur)

L'éditeur a trois zones : les **Sections** à gauche, le **texte** de la section au centre, les **Médias** en dessous.

### 3.1 Sections
- « + Section » ajoute une section, à nommer dans « Titre de la section ».
- « ↑ » et « ↓ » changent l'ordre des sections.
- « Supprimer » retire la section choisie, après confirmation.

### 3.2 Texte
L'éditeur de texte gère gras, italique, listes, couleurs, etc. Le texte est **enregistré tout seul** environ
une seconde après la dernière frappe (« Enregistré » s'affiche).

### 3.3 Médias
- **Glisser-déposer** des fichiers depuis l'Explorateur Windows dans la zone prévue, ou « Ajouter des fichiers… ».
- Formats acceptés : images **PNG, JPEG, GIF** ; vidéos **MP4** ; sons **MP3, WAV**. Les autres formats sont refusés avec un message.
- Chaque média a « Annoter » (images et vidéos) et « Retirer ».
- « Fichier introuvable » s'affiche si le fichier a été déplacé ou supprimé du disque : « Annoter » est alors désactivé.

### 3.4 Voir le résultat
« Mode apprenant » affiche le module comme le sportif le verra (voir §7).

---

## 4. Annoter une image fixe

1. Sur une image, cliquer sur « Annoter ».
2. « Nouvelle courbe » (courbe lisse qui passe par les points) ou « Nouveaux points ».
3. **Clic** sur l'image : ajoute un point. **Glisser** un point : le déplace. **Double-clic** sur un point : le retire.
4. Régler « Couleur » et « Épaisseur ».
5. « Enregistrer », puis « ← Éditeur ».

« Supprimer l'annotation » efface l'annotation sélectionnée dans la liste.

---

## 5. Annoter une vidéo

### 5.1 Lecture
| Commande | Effet |
|---|---|
| « Lecture » / « Pause » | Lance ou arrête la vidéo |
| « −1 image » / « +1 image » | Recule ou avance d'une seule image |
| Barre de progression | Se déplacer dans la vidéo |
| « Vitesse » | ×0,25, ×0,5, ×1 ou ×2 |
| « Anti-aliasing » | Décoché : dessin en escalier (pour comparer) ; coché : dessin lissé |

### 5.2 Courbes et points sur plusieurs images (images clés)
Le principe : on place l'annotation sur **quelques images** (images clés), le logiciel calcule les positions entre elles.

1. **Mettre en pause** (on ne modifie pas une annotation pendant la lecture).
2. « Nouvelle courbe » ou « Nouveaux points », puis cliquer sur la vidéo pour placer les points.
3. « Image clé ici » pour enregistrer cette position.
4. Avancer dans la vidéo, **déplacer les points** pour suivre le geste, puis de nouveau « Image clé ici ».
5. Recommencer sur 2 ou 3 moments du geste, puis lancer la lecture : l'annotation suit le mouvement.

| Commande | Effet |
|---|---|
| « ◀ Image clé » / « Image clé ▶ » | Saute à l'image clé précédente ou suivante |
| « Supprimer l'image clé » | Retire l'image clé de l'instant courant |
| « Interpolation » : LINEAIRE / LISSE | Mouvement en ligne droite, ou trajectoire lissée qui tient compte des images clés voisines |

**Conseil :** placer les images clés aux moments où le geste change de direction (préparation, armé, lâcher).

### 5.3 Zoom
1. « Zoom », puis tracer un rectangle sur la vidéo.
2. Une fenêtre s'ouvre avec la zone agrandie, **synchronisée** avec la vidéo : lecture, pause, vitesse et
   déplacement s'appliquent aux deux. Les annotations y sont redessinées à la bonne échelle.
3. On peut ouvrir **plusieurs zooms** (par exemple le poignet et les pieds).

### 5.4 Marqueurs (moments clés)
| Commande | Effet |
|---|---|
| « + Marqueur ici » | Crée un marqueur à l'instant courant, avec un nom (ex. : « Lâcher ») |
| « ◀ Marqueur » / « Marqueur ▶ » | Saute au marqueur précédent ou suivant |
| Menu « Marqueurs (n) » | Liste cliquable de tous les marqueurs |
| « Renommer » / « Supprimer » | Se placer d'abord sur le marqueur |

### 5.5 Enregistrer
« Enregistrer » sauve annotations et marqueurs. En quittant avec des modifications non enregistrées,
l'application demande « Enregistrer les modifications ? ».

---

## 6. Capteur de mouvement (optionnel)

Le panneau « Capteur » apparaît sous la vidéo **seulement si le service IoT est lancé**.

### 6.1 Enregistrer un geste
1. Lancer le service IoT, puis allumer l'ESP32 ou lancer le simulateur (voir `firmware/README.md`).
2. Ouvrir la vidéo, puis « ● Enregistrer une session ».
3. Lancer la caméra, puis faire un **appui long** sur le bouton du capteur avec la LED **dans le champ** :
   ce flash servira au recalage.
4. Faire le geste, puis « ■ Arrêter la session … » (le même bouton).

« Direct » affiche les mesures en temps réel pendant l'enregistrement.

### 6.2 Associer la session à la vidéo et la recaler
1. « Choisir une session », puis « Associer à la vidéo » : les courbes du capteur s'affichent sous la vidéo,
   avec un curseur qui suit la lecture.
2. Se placer **sur l'image où le flash de la LED est visible** (« −1 image » / « +1 image »).
3. « Recaler sur le flash » : capteur et vidéo sont alignés. Le pic de rotation du poignet doit tomber
   sur le lâcher du ballon.

| Autre commande | Effet |
|---|---|
| « Boutons → marqueurs » | Transforme les appuis courts sur le bouton du capteur en marqueurs de la vidéo |
| « Rejouer » | Renvoie une session enregistrée comme si le capteur était branché (mode secours) |
| « Délier » | Retire le lien entre la vidéo et la session |

### 6.3 Si le service IoT s'arrête
Le panneau affiche « Service IoT arrêté · la vidéo et les annotations restent utilisables ». Il suffit de
relancer `1-lancer-service-iot.bat` : le panneau le retrouve tout seul (« Service IoT de nouveau disponible. »).

---

## 7. Mode apprenant (le sportif)

- Navigation par « Chapitres », « ← Chapitre précédent » et « Chapitre suivant → ».
- Les vidéos se lisent avec leurs annotations, **sans pouvoir les modifier**. La vitesse, le zoom et les sauts « ◀ Marqueur » / « Marqueur ▶ » restent disponibles.
- Si une session capteur est associée, ses courbes s'affichent sous la vidéo.
- Les sons se lisent avec « ▶  Écouter » / « ❚❚  Pause ».
- « ← Éditeur » revient à l'édition.

---

## 8. Problèmes fréquents

| Problème | Solution |
|---|---|
| La fenêtre du `.bat` affiche « Aucun Java 21 ou plus récent trouvé » | Installer un JDK 21+ ou définir `JAVA_HOME` (voir `README.md`) |
| Le panneau « Capteur » n'apparaît pas | Le service IoT n'est pas lancé : lancer `1-lancer-service-iot.bat`, puis rouvrir la vidéo |
| Le service IoT affiche « Port … déjà utilisé » | Il est déjà lancé dans une autre fenêtre : fermer l'une des deux |
| Aucune mesure n'arrive du capteur | Même réseau Wi-Fi pour le PC et l'ESP32 ; autoriser Java dans le pare-feu Windows (réseau privé) |
| « Cette session ne contient pas de flash : recalage impossible » | Refaire un enregistrement avec un appui long sur le bouton au début |
| « Fichier introuvable » sur un média | Le fichier a été déplacé : le remettre à son emplacement ou l'ajouter à nouveau |
| Au démarrage : « Base de données illisible » | Accepter : l'ancienne base est **renommée** (pas supprimée) et l'application repart d'une base vide |
| Une vidéo ne se lit pas | Seul le MP4 (H.264) est pris en charge : convertir la vidéo, par exemple avec FFmpeg |
