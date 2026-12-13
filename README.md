# Projet 2 : Générateur d'applications d'entraînement sportif

Projet Java, Master 1 BIHAR, ESATIC. Binôme : M'BO Melvin Marc Emmanuel et EZIN Déric Stéphane. Enseignant : KONAN Hyacinthe.

## Prérequis

| Outil | Version | Remarque |
|---|---|---|
| **JDK** | **21 ou plus récent** (testé avec 21 et 23) | Java 17 ne suffit pas : le code utilise des nouveautés de Java 21 (`switch` sur les types). |
| **Maven** | 3.9 ou plus | Celui intégré à VS Code ou à Eclipse suffit. |
| **IDE** | **Eclipse 2026-09** (minimum 2023-12) **ou VS Code** avec l'« Extension Pack for Java » | Eclipse 2018 et les versions antérieures à 2023-12 ne comprennent pas Java 21. |

Vérifier sa version de Java dans un terminal :
```
java -version
```
Si elle affiche 17 ou moins, définir la variable d'environnement `JAVA_HOME` vers un JDK 21+ (par exemple `C:\Program Files\Java\jdk-23`)
et placer `%JAVA_HOME%\bin` **en tête** du `Path`, puis rouvrir le terminal.

### Installer Eclipse 2026-09 (Windows)
1. Télécharger le zip officiel : <https://download.eclipse.org/technology/epp/downloads/release/2026-09/R/eclipse-java-2026-09-R-win32-x86_64.zip>
2. Le décompresser, par exemple dans `C:\Users\<nom>\eclipse\java-2026-09` (pas d'installation : un ancien Eclipse peut rester à côté).
3. Lancer `eclipse\eclipse.exe`. Il contient son propre Java 25.
4. Choisir un workspace **en dehors** du projet (par exemple `C:\Users\<nom>\eclipse-workspace`).
5. *File → Import → Maven → Existing Maven Projects*, puis sélectionner le dossier du projet : les 6 modules apparaissent.
6. Si Eclipse réclame un JDK 21 : *Window → Preferences → Java → Installed JREs → Add*, puis choisir le dossier du JDK.

> ⚠️ Pour retirer le projet d'Eclipse, toujours laisser **décochée** la case « Delete project contents on disk » : cochée, elle efface les fichiers du projet sur le disque.

## Modules
| Module | Rôle |
|---|---|
| `core` | Modèle et logique métier (aucune dépendance) |
| `persistence` | SQLite / JDBC, export JSON |
| `iot-client` | Client du service IoT (optionnel) |
| `ia-posture` | Détection de posture par IA (modèle MoveNet, exécuté en local avec ONNX Runtime) |
| `app` | Application JavaFX |
| `iot-service` | Microservice IoT, processus séparé |
| `firmware/` | Code ESP32 (hors Maven) |

L'application fonctionne **sans** le service IoT.

## Correspondance avec le sujet

L'application sert à **n'importe quel sport** (champ « sport » libre). Le basket n'est que l'exemple du kit de démonstration.

### Étape de base

| Demandé par le sujet | À quoi ça sert | Ce qu'on a fait | État |
|---|---|---|---|
| Générer des documents multimédia à la souris | L'entraîneur n'est pas informaticien : il doit pouvoir créer un cours sans écrire une ligne de code | Éditeur de modules : sections, glisser-déposer, boutons | ✅ |
| Texte HTML | Expliquer le geste avec des consignes mises en forme (titres, gras, listes) et des erreurs à éviter | Éditeur de texte riche (HTMLEditor), affiché en HTML (WebView) | ✅ |
| Images fixes ou animées (GIF, JPEG…) | Montrer une position clé (l'armé, le lâcher) ou un petit mouvement en boucle | PNG, JPEG, GIF animés | ✅ |
| Vidéos MPEG2 / MPEG4 | Montrer le geste réel, filmé, que l'apprenant va imiter | MP4 (H.264) ✅ ; MPEG-2 non lu par JavaFX → conversion préalable avec FFmpeg | ⚠️ partiel, assumé |
| Sons | Ajouter un commentaire audio de l'entraîneur, un rythme ou un signal sonore | MP3, WAV | ✅ |

### Étape intermédiaire

| Demandé | À quoi ça sert | Fait | État |
|---|---|---|---|
| Points et courbes (splines interpolantes passant par les points de contrôle) sur image fixe | Indiquer précisément sur une photo où regarder (poignet, coude) et dessiner la trajectoire idéale | Splines de Catmull-Rom centripètes ; annotateur d'images | ✅ |
| Points et courbes sur vidéo, avec interpolation | Faire suivre le geste par le dessin pendant la lecture, sans redessiner sur chacune des 30 images par seconde | Images clés + interpolation linéaire ou lissée | ✅ |
| Zoom sur une zone, affiché en même temps que la vidéo | Voir un détail (la main, le pied) tout en gardant le geste entier sous les yeux | Rectangle → fenêtre de zoom ; un seul lecteur pour toutes les vues, donc synchronisée par construction | ✅ |

### Étape avancée

| Demandé | À quoi ça sert | Fait | État |
|---|---|---|---|
| Plusieurs zooms simultanés | Observer en même temps deux parties du corps qui doivent se coordonner (les jambes qui poussent et le poignet qui lâche) | Autant de fenêtres que de rectangles tracés | ✅ |
| Anti-aliasing | Avoir des courbes nettes et lisibles, sans effet d'escalier, surtout quand on zoome | Case à cocher : courbes lissées ou en escalier, pour comparer | ✅ |
| Plusieurs vitesses de défilement | Décomposer un geste trop rapide à l'œil nu (au ralenti) ou revoir l'enchaînement complet (accéléré) | ×0,25, ×0,5, ×1, ×2 et image par image | ✅ |
| Marquer une image et y sauter (créer, détruire, suivant, précédent, sauvegarde sur disque) | Retrouver tout de suite les moments importants (« Armé », « Lâcher ») sans chercher dans la vidéo, et les retrouver au prochain lancement | Marqueurs nommés, navigation, repères sur la frise, sauvegarde en base et en JSON | ✅ |

### Exigences générales et technologies

| Demandé | À quoi ça sert | Fait | État |
|---|---|---|---|
| Surimpressions faciles à modifier et à ajouter | Faire évoluer l'outil (flèches, angles…) sans tout réécrire ; chaque sport a ses besoins | Point d'extension : interface `RenduAnnotation` + registre ; 2 types (points, courbes) | ✅ (montré avec 2 types) |
| Ergonomie, « un point crucial » | Que l'entraîneur et le sportif l'utilisent vraiment : un outil compliqué est abandonné | Souris, 3 clics au plus, sauvegarde automatique, messages clairs | ✅ (à confirmer à l'écran) |
| JMF | Lire et contrôler la vidéo depuis Java (lecture, pause, vitesse, position) | Remplacé par **JavaFX Media**, son successeur (JMF est abandonné depuis 2003) | ⚠️ écart justifié dans le rapport |
| JDBC (ou dbSwing) | Enregistrer les modules, annotations et marqueurs pour les retrouver plus tard | JDBC + SQLite | ✅ |
| Classe Bidi (bibliographie) | Afficher correctement un texte qui mélange langues de gauche à droite et de droite à gauche (arabe, hébreu) | Non utilisée : texte en français, déjà géré par le composant HTML | ⚠️ c'est une référence, pas une exigence |

### En plus du sujet

| Ajout | À quoi ça sert | État |
|---|---|---|
| Extension IoT (capteur ESP32 + microservice + simulateur) | Mesurer le geste en chiffres (vitesse de rotation du poignet) et le faire coïncider avec l'image | ✅ avec le simulateur ; capteur réel non monté |
| Assistance IA : détection de la posture | Placer en un clic les points d'un bras ou d'une jambe sur l'image ; l'entraîneur les ajuste puis valide (« l'IA propose, l'humain décide ») | ✅ ; calcul en local, sans Internet |
| 76 tests automatisés, dont 18 de panne | Prouver que ça marche et éviter un plantage pendant la démo | ✅ |
| Version prête à lancer + manuel d'utilisation | Démarrer en double-clic sur n'importe quel poste, sans installer d'outils de développement | ✅ |

## Commandes
```bash
mvn clean install                 # compile tout et lance les tests
mvn -pl app javafx:run            # lance l'application
mvn -pl iot-service exec:java     # lance le service IoT (optionnel)
mvn -DskipTests package           # jars exécutables : app/target/projet2-app.jar, iot-service/target/projet2-iot-service.jar
```

## Version prête à lancer (sans IDE)
Le dossier `dist/` contient les deux jars et des fichiers `.bat` pour Windows : il suffit de Java 21 ou plus.
Voir `dist/README.md`.

## Tests
76 tests JUnit, dont 18 **tests de panne** (service IoT absent, muet, coupé en plein direct, relancé ;
capteur qui envoie des paquets abîmés ; ports déjà pris ; arrêt brutal ; base de données illisible).
Détail dans `docs/CAHIER_DES_CHARGES.md` §15.1.

## Assistance IA (module `ia-posture`)
- Modèle : MoveNet SinglePose Lightning (Google, licence Apache 2.0), fichier ONNX de 9,4 Mo inclus dans le jar.
  Origine et empreinte SHA-256 : `ia-posture/src/main/resources/ia/NOTICE-MODELE.md`.
- Dans le lecteur : choisir la chaîne (bras, jambe, tronc et bras) puis **Détecter (IA)**. Les points proposés
  remplissent l'annotation sélectionnée ; on les ajuste puis on clique **Image clé ici**.
- **Plusieurs joueurs à l'image ?** Le modèle ne suit qu'une personne. Ouvrir d'abord un **Zoom** sur le joueur :
  si une fenêtre de zoom est ouverte, l'IA n'analyse que la zone du dernier zoom, puis replace les points dans l'image.
- Sur nos vidéos réelles, les jambes sont bien détectées (confiance 0,43 à 0,64) ; les bras moins quand le ballon les cache.
- Sous le seuil de confiance (0,2), rien n'est proposé : on place les points à la main, comme avant.
- ONNX Runtime est **figé en 1.18.0** : à partir de 1.19, sa bibliothèque native exige `msvcp140.dll` ≥ 14.40,
  alors que le JDK livre souvent une version plus ancienne, chargée en premier ; la JVM plante au premier appel.
- Le jar de l'application passe de 60 à 98 Mo (bibliothèque native + modèle).

## Documentation
- `docs/PRD.md`
- `docs/CAHIER_DES_CHARGES.md`
- `docs/PLAN_IMPLEMENTATION.md`
- `docs/MANUEL_UTILISATION.md` (manuel d'utilisation)
- `firmware/README.md` et `firmware/cablage.svg` (capteur et câblage)
