package ci.esatic.projet2.iotservice.prototype;

/**
 * Démo sans ESP32 : rejoue demo/capteur/session-tir.txt vers le service IoT (localhost:4210).
 * Synchronisé avec demo/videos/tir-suspension.mp4.
 * À lancer depuis VS Code (bouton Run) : le dossier de travail est la racine du projet TP_JAVA.
 */
public final class DemoCapteurTir {

    private DemoCapteurTir() {
    }

    public static void main(String[] args) throws Exception {
        SimulateurCapteur.main(new String[] {"--fichier", "demo/capteur/session-tir.txt"});
    }
}
