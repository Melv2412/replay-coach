# Version prête à lancer (Windows)

Il faut seulement **Java 21 ou plus récent**. JavaFX est inclus dans le jar.

Les `.bat` trouvent Java tout seuls (`trouver-java.bat`), dans cet ordre : `JAVA_HOME`, les dossiers
d'installation habituels (`C:\Program Files\Java\jdk-…`, Adoptium, Microsoft…), le Java fourni avec
Eclipse dans `%USERPROFILE%\eclipse\`, puis le `java` du `Path`. Ils indiquent le Java utilisé, et
s'arrêtent avec un message clair si aucun Java 21+ n'est trouvé (par exemple si seul Java 17 est installé).

| Fichier | Rôle |
|---|---|
| `3-lancer-application.bat` | Lance l'application. Suffit à elle seule : l'IoT est optionnel. |
| `1-lancer-service-iot.bat` | Lance le microservice IoT (port HTTP 7070, port UDP 4210). |
| `2-simulateur-tir.bat` / `2-simulateur-dribble.bat` | Remplacent l'ESP32 : rejouent les sessions de `demo/capteur`. |
| `trouver-java.bat` | Utilisé par les autres `.bat` : cherche un Java 21+. Ne pas le lancer seul. |
| `projet2-app.jar` | Application JavaFX (core + persistence + iot-client + ia-posture avec son modèle + JavaFX Windows), environ 98 Mo. |
| `projet2-iot-service.jar` | Microservice IoT + simulateur. |

## Démo complète avec capteur simulé

1. `1-lancer-service-iot.bat` (laisser la fenêtre ouverte) ;
2. `3-lancer-application.bat`, ouvrir la vidéo `demo/videos/tir-suspension.mp4` → le panneau « Capteur » apparaît ;
3. « ● Enregistrer une session », puis `2-simulateur-tir.bat` ; arrêter la session à la fin ;
4. « Associer à la vidéo », se placer sur le flash (0,5 s) puis « Recaler sur le flash ».

## Démo sans IoT

Lancer seulement `3-lancer-application.bat` : tout fonctionne (médias, annotations, zoom, marqueurs),
le panneau capteur n'apparaît simplement pas.

## En ligne de commande

```
java -jar projet2-app.jar
java -jar projet2-iot-service.jar --http 7070 --udp 4210 --base C:\chemin\iot-service.db
```

Les jars sont reconstruits par `mvn -DskipTests package` (voir `app/target` et `iot-service/target`).
