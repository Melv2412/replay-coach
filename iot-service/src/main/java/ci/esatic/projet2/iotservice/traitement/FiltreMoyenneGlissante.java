package ci.esatic.projet2.iotservice.traitement;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur.Mesure;

/**
 * Lisse le bruit du capteur : chaque valeur est remplacée par la moyenne des N dernières mesures.
 * Avec N = 5 à 100 Hz, la moyenne porte sur 50 ms : le bruit diminue sans effacer un geste rapide.
 */
public final class FiltreMoyenneGlissante {

    private final int taille;
    private final double[][] fenetre; // [taille][6 axes]
    private int position;
    private int remplies;

    public FiltreMoyenneGlissante(int taille) {
        if (taille < 1) {
            throw new IllegalArgumentException("La taille du filtre doit être au moins 1");
        }
        this.taille = taille;
        this.fenetre = new double[taille][6];
    }

    public synchronized Mesure appliquer(Mesure m) {
        double[] v = {m.ax(), m.ay(), m.az(), m.gx(), m.gy(), m.gz()};
        fenetre[position] = v;
        position = (position + 1) % taille;
        remplies = Math.min(remplies + 1, taille);

        double[] somme = new double[6];
        for (int i = 0; i < remplies; i++) {
            for (int k = 0; k < 6; k++) {
                somme[k] += fenetre[i][k];
            }
        }
        for (int k = 0; k < 6; k++) {
            somme[k] /= remplies;
        }
        return new Mesure(m.tMs(), somme[0], somme[1], somme[2], somme[3], somme[4], somme[5]);
    }

    /** Oublie l'historique (nouvelle session, capteur redémarré). */
    public synchronized void reinitialiser() {
        position = 0;
        remplies = 0;
    }
}
