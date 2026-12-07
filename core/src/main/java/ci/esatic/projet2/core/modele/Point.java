package ci.esatic.projet2.core.modele;

/**
 * Point en coordonnées RELATIVES à l'image : x et y entre 0 et 1.
 * (0,0) = coin haut-gauche, (1,1) = coin bas-droit.
 * Ainsi une annotation ne dépend ni de la taille de la fenêtre ni de la résolution de la vidéo.
 */
public record Point(double x, double y) {

    public Point {
        if (!dansIntervalle(x) || !dansIntervalle(y)) {
            throw new IllegalArgumentException("Coordonnées relatives attendues entre 0 et 1 : (" + x + ", " + y + ")");
        }
    }

    private static boolean dansIntervalle(double v) {
        return !Double.isNaN(v) && v >= 0.0 && v <= 1.0;
    }
}
