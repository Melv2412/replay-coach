package ci.esatic.projet2.iotservice.prototype;

/**
 * Démo sans ESP32 : rejoue demo/capteur/session-dribble.txt vers le service IoT (localhost:4210).
 * Synchronisé avec demo/videos/dribble.mp4.
 * À lancer depuis VS Code (bouton Run) : le dossier de travail est la racine du projet TP_JAVA.
 */
public final class DemoCapteurDribble {

    private DemoCapteurDribble() {
    }

    public static void main(String[] args) throws Exception {
        SimulateurCapteur.main(new String[] {"--fichier", "demo/capteur/session-dribble.txt"});
    }
}
