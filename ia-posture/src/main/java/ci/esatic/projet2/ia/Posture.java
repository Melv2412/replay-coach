package ci.esatic.projet2.ia;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ci.esatic.projet2.core.modele.Point;

/**
 * Résultat d'une détection : pour chaque articulation, sa position (relative à l'image, entre 0 et 1,
 * comme les annotations) et la confiance du modèle (entre 0 et 1).
 */
public final class Posture {

    /** Confiance moyenne minimale pour proposer une chaîne : en dessous, le modèle devine. */
    public static final double SEUIL_PAR_DEFAUT = 0.2;

    /** Position et confiance d'une articulation. */
    public record PointCle(Point position, double confiance) {
    }

    private final Map<Articulation, PointCle> points;

    public Posture(Map<Articulation, PointCle> points) {
        if (points.size() != Articulation.values().length) {
            throw new IllegalArgumentException("Une posture compte " + Articulation.values().length
                    + " articulations, reçu " + points.size());
        }
        this.points = new EnumMap<>(points);
    }

    public PointCle get(Articulation a) {
        return points.get(a);
    }

    /**
     * Ramène une posture détectée dans une zone de l'image (x, y, largeur, hauteur, relatifs à l'image
     * entière) aux coordonnées de l'image entière. Sert quand l'entraîneur a cadré l'athlète avec un zoom.
     */
    public Posture dansZone(double x, double y, double largeur, double hauteur) {
        Map<Articulation, PointCle> m = new EnumMap<>(Articulation.class);
        points.forEach((a, p) -> m.put(a, new PointCle(new Point(
                x + p.position().x() * largeur, y + p.position().y() * hauteur), p.confiance())));
        return new Posture(m);
    }

    /** Confiance moyenne des articulations de la chaîne. */
    public double confiance(Chaine chaine) {
        return chaine.articulations().stream().mapToDouble(a -> points.get(a).confiance()).average().orElse(0);
    }

    /**
     * Points de la chaîne, dans l'ordre, si le modèle est assez sûr de lui ; sinon vide
     * (l'entraîneur place alors les points à la main, comme avant).
     */
    public Optional<List<Point>> points(Chaine chaine, double seuil) {
        if (confiance(chaine) < seuil) {
            return Optional.empty();
        }
        List<Point> resultat = new ArrayList<>();
        for (Articulation a : chaine.articulations()) {
            resultat.add(points.get(a).position());
        }
        return Optional.of(resultat);
    }
}
