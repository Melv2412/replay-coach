# Projet 2 : Générateur d'applications d'entraînement sportif

Projet Java, Master 1 BIHAR, ESATIC. Binôme : M'BO Melvin et Déric.

## Prérequis
- JDK 21
- Maven 3.9 ou plus (ou celui intégré à VS Code / Eclipse)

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
