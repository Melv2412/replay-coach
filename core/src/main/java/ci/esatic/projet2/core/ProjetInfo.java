package ci.esatic.projet2.core;

/**
 * Informations générales sur l'application.
 * Le module core ne dépend d'aucun autre module (ni interface, ni base de données).
 */
public final class ProjetInfo {

    public static final String NOM = "Projet 2 - Entraînement sportif";
    public static final String VERSION = "0.1.0";

    private ProjetInfo() {
    }

    /** Titre affiché dans la barre de la fenêtre. */
    public static String titreFenetre() {
        return NOM + " (v" + VERSION + ")";
    }
}
