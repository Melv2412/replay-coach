# Projet 2 : Générateur d'applications d'entraînement sportif

Projet Java, Master 1 BIHAR, ESATIC. Binôme : M'BO Melvin et Déric.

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
5. *File → Import → Maven → Existing Maven Projects*, puis sélectionner le dossier du projet : les 5 modules apparaissent.
6. Si Eclipse réclame un JDK 21 : *Window → Preferences → Java → Installed JREs → Add*, puis choisir le dossier du JDK.

> ⚠️ Pour retirer le projet d'Eclipse, toujours laisser **décochée** la case « Delete project contents on disk » : cochée, elle efface les fichiers du projet sur le disque.

## Modules
| Module | Rôle |
|---|---|
| `core` | Modèle et logique métier (aucune dépendance) |
| `persistence` | SQLite / JDBC, export JSON |
| `iot-client` | Client du service IoT (optionnel) |
| `app` | Application JavaFX |
| `iot-service` | Microservice IoT, processus séparé |
| `firmware/` | Code ESP32 (hors Maven) |

L'application fonctionne **sans** le service IoT.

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
64 tests JUnit, dont 18 **tests de panne** (service IoT absent, muet, coupé en plein direct, relancé ;
capteur qui envoie des paquets abîmés ; ports déjà pris ; arrêt brutal ; base de données illisible).
Détail dans `docs/CAHIER_DES_CHARGES.md` §15.1.

## Documentation
- `docs/PRD.md`
- `docs/CAHIER_DES_CHARGES.md`
- `docs/PLAN_IMPLEMENTATION.md`
- `docs/MANUEL_UTILISATION.md` (manuel d'utilisation)
- `firmware/README.md` et `firmware/cablage.svg` (capteur et câblage)
