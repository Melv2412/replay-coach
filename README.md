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
```

## Documentation
- `docs/PRD.md`
- `docs/CAHIER_DES_CHARGES.md`
- `docs/PLAN_IMPLEMENTATION.md`
