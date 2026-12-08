package ci.esatic.projet2.core.calcul;

/**
 * Alignement de l'horloge du capteur sur la vidéo (docs/CAHIER_DES_CHARGES.md §8.3).
 *
 * Le capteur compte le temps depuis son démarrage ; la vidéo depuis son début. Le flash de la LED
 * est un instant connu des DEUX côtés : le capteur l'a horodaté (tFlash), et on le voit à l'image (vFlash).
 *
 *   décalage = vFlash − tFlash      puis      temps vidéo = temps capteur + décalage
 */
public final class Recalage {

    private Recalage() {
    }

    /** Décalage obtenu en plaçant la vidéo sur l'image où le flash est visible. */
    public static long decalageParFlash(long tempsVideoDuFlashMs, long tempsCapteurDuFlashMs) {
        return tempsVideoDuFlashMs - tempsCapteurDuFlashMs;
    }

    /** Décalage par défaut, sans flash : le début de la session est placé au début de la vidéo. */
    public static long decalageParDefaut(long premierTempsCapteurMs) {
        return -premierTempsCapteurMs;
    }

    public static long versTempsVideo(long tempsCapteurMs, long decalageMs) {
        return tempsCapteurMs + decalageMs;
    }

    public static long versTempsCapteur(long tempsVideoMs, long decalageMs) {
        return tempsVideoMs - decalageMs;
    }
}
