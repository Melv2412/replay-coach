package ci.esatic.projet2.core.calcul;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Point;

/**
 * Calcule la position des points de contrôle d'une annotation à n'importe quel instant,
 * à partir de ses images clés.
 *
 * Règles :
 *  - en dehors de [debutMs, finMs] : l'annotation n'est pas visible (Optional.empty) ;
 *  - aucune image clé : rien à afficher ;
 *  - une seule image clé (cas d'une image fixe) : les points ne bougent pas ;
 *  - avant la première image clé : position de la première ; après la dernière : position de la dernière ;
 *  - entre deux images clés : interpolation (linéaire ou lissée).
 *
 * Si deux images clés n'ont pas le même nombre de points, elles sont d'abord
 * rééchantillonnées le long de leur tracé pour en avoir autant.
 */
public final class Interpolateur {

    private Interpolateur() {
    }

    /** Points de contrôle de l'annotation à l'instant t, ou vide si elle n'est pas visible. */
    public static Optional<List<Point>> pointsA(Annotation annotation, long tMs, ModeInterpolation mode) {
        if (!annotation.estVisibleA(tMs) || annotation.getImagesCles().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(pointsA(annotation.getImagesCles(), tMs, mode));
    }

    /** Version sans intervalle de visibilité : utile pour l'édition et les tests. */
    public static List<Point> pointsA(List<ImageCle> imagesCles, long tMs, ModeInterpolation mode) {
        int n = imagesCles.size();
        if (n == 0) {
            return List.of();
        }
        ImageCle premiere = imagesCles.get(0);
        ImageCle derniere = imagesCles.get(n - 1);
        if (n == 1 || tMs <= premiere.getTempsMs()) {
            return premiere.getPoints();
        }
        if (tMs >= derniere.getTempsMs()) {
            return derniere.getPoints();
        }

        // Image clé juste avant (i) et juste après (i + 1) l'instant t.
        int i = 0;
        while (imagesCles.get(i + 1).getTempsMs() < tMs) {
            i++;
        }
        ImageCle avant = imagesCles.get(i);
        ImageCle apres = imagesCles.get(i + 1);
        if (apres.getTempsMs() == tMs) {
            return apres.getPoints();
        }
        double u = (double) (tMs - avant.getTempsMs()) / (apres.getTempsMs() - avant.getTempsMs());

        return mode == ModeInterpolation.LISSE
                ? lisse(imagesCles, i, tMs)
                : lineaire(avant.getPoints(), apres.getPoints(), u);
    }

    // ---------------------------------------------------------------- linéaire

    static List<Point> lineaire(List<Point> a, List<Point> b, double u) {
        int nb = Math.max(a.size(), b.size());
        List<Point> pa = reechantillonner(a, nb);
        List<Point> pb = reechantillonner(b, nb);
        List<Point> resultat = new ArrayList<>(nb);
        for (int k = 0; k < nb; k++) {
            resultat.add(SplineCatmullRom.borne(new double[] {
                    pa.get(k).x() + u * (pb.get(k).x() - pa.get(k).x()),
                    pa.get(k).y() + u * (pb.get(k).y() - pa.get(k).y())}));
        }
        return resultat;
    }

    // ---------------------------------------------------------------- lissé

    /**
     * Interpolation lissée entre les images clés i et i+1 (spline d'Hermite cubique dont les tangentes
     * sont celles de Catmull-Rom, calculées avec les images clés voisines i-1 et i+2).
     * La position passe exactement par chaque image clé, mais le mouvement n'a pas d'à-coup.
     */
    static List<Point> lisse(List<ImageCle> ic, int i, long tMs) {
        int dernier = ic.size() - 1;
        ImageCle k0 = ic.get(Math.max(i - 1, 0));
        ImageCle k1 = ic.get(i);
        ImageCle k2 = ic.get(i + 1);
        ImageCle k3 = ic.get(Math.min(i + 2, dernier));

        int nb = Math.max(Math.max(k0.getPoints().size(), k1.getPoints().size()),
                Math.max(k2.getPoints().size(), k3.getPoints().size()));
        List<Point> p0 = reechantillonner(k0.getPoints(), nb);
        List<Point> p1 = reechantillonner(k1.getPoints(), nb);
        List<Point> p2 = reechantillonner(k2.getPoints(), nb);
        List<Point> p3 = reechantillonner(k3.getPoints(), nb);

        double t0 = k0.getTempsMs();
        double t1 = k1.getTempsMs();
        double t2 = k2.getTempsMs();
        double t3 = k3.getTempsMs();
        double h = t2 - t1;
        double s = (tMs - t1) / h;

        // Polynômes de base d'Hermite
        double h00 = 2 * s * s * s - 3 * s * s + 1;
        double h10 = s * s * s - 2 * s * s + s;
        double h01 = -2 * s * s * s + 3 * s * s;
        double h11 = s * s * s - s * s;

        List<Point> resultat = new ArrayList<>(nb);
        for (int k = 0; k < nb; k++) {
            double[] m1 = tangente(p0.get(k), p2.get(k), t0, t2);
            double[] m2 = tangente(p1.get(k), p3.get(k), t1, t3);
            double x = h00 * p1.get(k).x() + h10 * h * m1[0] + h01 * p2.get(k).x() + h11 * h * m2[0];
            double y = h00 * p1.get(k).y() + h10 * h * m1[1] + h01 * p2.get(k).y() + h11 * h * m2[1];
            resultat.add(SplineCatmullRom.borne(new double[] {x, y}));
        }
        return resultat;
    }

    /**
     * Vitesse (en unités par ms) au point courant : pente entre le voisin d'avant et celui d'après.
     * Aux extrémités, l'un des deux voisins est l'image clé elle-même : la pente devient
     * simplement celle du segment disponible.
     */
    private static double[] tangente(Point avant, Point apres, double ta, double tb) {
        if (tb == ta) {
            return new double[] {0, 0};
        }
        return new double[] {(apres.x() - avant.x()) / (tb - ta), (apres.y() - avant.y()) / (tb - ta)};
    }

    // ---------------------------------------------------------------- rééchantillonnage

    /**
     * Renvoie n points répartis régulièrement le long de la polyligne (premier et dernier points conservés).
     * Si la liste a déjà n points, elle est renvoyée telle quelle.
     */
    public static List<Point> reechantillonner(List<Point> points, int n) {
        if (points.size() == n || points.isEmpty()) {
            return points;
        }
        if (points.size() == 1) {
            List<Point> copies = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                copies.add(points.get(0));
            }
            return copies;
        }
        if (n == 1) {
            return List.of(points.get(0));
        }

        double[] cumul = new double[points.size()];
        for (int k = 1; k < points.size(); k++) {
            Point a = points.get(k - 1);
            Point b = points.get(k);
            cumul[k] = cumul[k - 1] + Math.hypot(b.x() - a.x(), b.y() - a.y());
        }
        double total = cumul[cumul.length - 1];
        List<Point> resultat = new ArrayList<>(n);
        int seg = 1;
        for (int k = 0; k < n; k++) {
            double cible = total * k / (n - 1);
            while (seg < cumul.length - 1 && cumul[seg] < cible) {
                seg++;
            }
            Point a = points.get(seg - 1);
            Point b = points.get(seg);
            double longueur = cumul[seg] - cumul[seg - 1];
            double f = longueur == 0 ? 0 : (cible - cumul[seg - 1]) / longueur;
            resultat.add(SplineCatmullRom.borne(new double[] {a.x() + f * (b.x() - a.x()), a.y() + f * (b.y() - a.y())}));
        }
        return resultat;
    }
}
