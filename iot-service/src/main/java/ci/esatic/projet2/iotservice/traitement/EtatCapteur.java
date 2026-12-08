package ci.esatic.projet2.iotservice.traitement;

/**
 * État du capteur vu par le service : connecté ou non, fréquence réelle, Wi-Fi, batterie.
 * Le capteur est considéré connecté s'il a envoyé quelque chose dans la dernière seconde.
 */
public final class EtatCapteur {

    /** Photographie de l'état, envoyée par /health. */
    public record Photo(boolean connecte, double frequenceHz, Integer rssiDbm, Integer batteriePourcent) {
    }

    private static final long DELAI_DECONNEXION_MS = 1000;

    private long dernierMessageMs = -1;
    private long debutSecondeMs = -1;
    private int mesuresSecondeEnCours;
    private double frequenceHz;
    private Integer rssi;
    private Integer batterie;

    public synchronized void messageRecu(long maintenantMs) {
        dernierMessageMs = maintenantMs;
    }

    public synchronized void mesureRecue(long maintenantMs) {
        messageRecu(maintenantMs);
        if (debutSecondeMs < 0) {
            debutSecondeMs = maintenantMs;
        }
        mesuresSecondeEnCours++;
        long ecoule = maintenantMs - debutSecondeMs;
        if (ecoule >= 1000) {
            frequenceHz = mesuresSecondeEnCours * 1000.0 / ecoule;
            mesuresSecondeEnCours = 0;
            debutSecondeMs = maintenantMs;
        }
    }

    public synchronized void etatRecu(int rssiDbm, int batteriePourcent, long maintenantMs) {
        messageRecu(maintenantMs);
        this.rssi = rssiDbm;
        this.batterie = batteriePourcent < 0 ? null : batteriePourcent;
    }

    public synchronized Photo photo(long maintenantMs) {
        boolean connecte = dernierMessageMs >= 0 && maintenantMs - dernierMessageMs <= DELAI_DECONNEXION_MS;
        return new Photo(connecte, connecte ? Math.round(frequenceHz * 10) / 10.0 : 0, connecte ? rssi : null,
                connecte ? batterie : null);
    }
}
