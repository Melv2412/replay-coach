package ci.esatic.projet2.iotclient;

import java.util.List;

/** Données échangées avec le service IoT, vues par l'application. */
public final class IotTypes {

    private IotTypes() {
    }

    /** Réponse de /health. */
    public record EtatService(boolean capteurConnecte, double frequenceHz, Integer rssiDbm, Integer batteriePourcent,
            Long sessionEnCours, boolean rejeuEnCours) {
    }

    /** Résumé d'une session enregistrée. */
    public record SessionCapteur(long id, String debut, String fin, Double frequenceHz, Long tFlashMs,
            int nbMesures, long dureeMs) {

        public boolean enCours() {
            return fin == null;
        }
    }

    /** Une mesure : accélérations en m/s², rotations en °/s. */
    public record MesureCapteur(long tMs, double ax, double ay, double az, double gx, double gy, double gz) {

        /** Intensité de l'accélération, quel que soit le sens. */
        public double normeAcceleration() {
            return Math.sqrt(ax * ax + ay * ay + az * az);
        }
    }

    /** Événement ponctuel : BOUTON ou FLASH. */
    public record EvenementCapteur(long tMs, String type) {

        public boolean estBouton() {
            return "BOUTON".equals(type);
        }
    }

    /** Toutes les données d'une session. */
    public record DonneesSession(SessionCapteur session, List<MesureCapteur> mesures, List<EvenementCapteur> evenements) {
    }

    /** Message reçu sur le flux en direct. */
    public sealed interface MessageDirect permits MesureDirecte, BoutonDirect, FlashDirect, EtatDirect {
    }

    public record MesureDirecte(MesureCapteur mesure) implements MessageDirect {
    }

    public record BoutonDirect(long tMs) implements MessageDirect {
    }

    public record FlashDirect(long tMs) implements MessageDirect {
    }

    public record EtatDirect(Integer rssiDbm, Integer batteriePourcent) implements MessageDirect {
    }
}
