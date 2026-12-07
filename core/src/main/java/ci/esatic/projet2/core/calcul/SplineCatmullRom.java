package ci.esatic.projet2.core.calcul;

import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.core.modele.Point;

/**
 * Spline de Catmull-Rom CENTRIPÈTE : une courbe lisse qui passe EXACTEMENT par chaque point de contrôle
 * (c'est ce que le sujet appelle une « spline interpolante »).
 *
 * Pourquoi la version centripète (alpha = 0,5) ? Avec la version classique, la courbe peut faire
 * des boucles ou des pointes quand deux points sont proches. La version centripète l'évite.
 *
 * Principe, pour chaque segment entre P1 et P2 :
 *  1. on prend aussi le point d'avant (P0) et celui d'après (P3) ;
 *  2. on attribue à chaque point un « temps » t0..t3 qui dépend de la distance entre eux ;
 *  3. on calcule la courbe par interpolations successives (algorithme de Barry et Goldman).
 * Aux extrémités, P0 et P3 n'existent pas : on les crée par symétrie.
 */
public final class SplineCatmullRom {

    private static final double ALPHA = 0.5;
    private static final double EPSILON = 1e-9;

    private SplineCatmullRom() {
    }

    /**
     * Calcule les points de la courbe.
     *
     * @param controle          points cliqués par l'utilisateur
     * @param pointsParSegment  finesse du tracé entre deux points de contrôle (au moins 1)
     * @return la polyligne à dessiner ; elle commence par le premier point de contrôle,
     *         finit par le dernier et passe par tous les autres
     */
    public static List<Point> echantillonner(List<Point> controle, int pointsParSegment) {
        if (pointsParSegment < 1) {
            throw new IllegalArgumentException("pointsParSegment doit être au moins 1");
        }
        if (controle == null || controle.isEmpty()) {
            return List.of();
        }
        if (controle.size() == 1) {
            return List.of(controle.get(0));
        }

        int n = controle.size();
        List<Point> courbe = new ArrayList<>((n - 1) * pointsParSegment + 1);
        for (int i = 0; i < n - 1; i++) {
            double[] p0 = i == 0 ? symetrique(controle.get(1), controle.get(0)) : xy(controle.get(i - 1));
            double[] p1 = xy(controle.get(i));
            double[] p2 = xy(controle.get(i + 1));
            double[] p3 = i + 2 < n ? xy(controle.get(i + 2)) : symetrique(controle.get(n - 2), controle.get(n - 1));

            courbe.add(controle.get(i)); // passe exactement par le point de contrôle
            for (int k = 1; k < pointsParSegment; k++) {
                courbe.add(borne(segment(p0, p1, p2, p3, (double) k / pointsParSegment)));
            }
        }
        courbe.add(controle.get(n - 1));
        return courbe;
    }

    /** Point de la courbe sur le segment P1 → P2, pour u entre 0 (P1) et 1 (P2). */
    static double[] segment(double[] p0, double[] p1, double[] p2, double[] p3, double u) {
        double t0 = 0;
        double t1 = t0 + intervalle(p0, p1);
        double t2 = t1 + intervalle(p1, p2);
        double t3 = t2 + intervalle(p2, p3);
        double t = t1 + u * (t2 - t1);

        double[] a1 = melange(p0, p1, t0, t1, t);
        double[] a2 = melange(p1, p2, t1, t2, t);
        double[] a3 = melange(p2, p3, t2, t3, t);
        double[] b1 = melange(a1, a2, t0, t2, t);
        double[] b2 = melange(a2, a3, t1, t3, t);
        return melange(b1, b2, t1, t2, t);
    }

    /** Écart de « temps » entre deux points : distance^alpha (jamais nul pour éviter une division par 0). */
    private static double intervalle(double[] a, double[] b) {
        double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
        return Math.max(Math.pow(d, ALPHA), EPSILON);
    }

    /** Interpolation linéaire entre a (au temps ta) et b (au temps tb), évaluée au temps t. */
    private static double[] melange(double[] a, double[] b, double ta, double tb, double t) {
        double wa = (tb - t) / (tb - ta);
        double wb = (t - ta) / (tb - ta);
        return new double[] {wa * a[0] + wb * b[0], wa * a[1] + wb * b[1]};
    }

    /** Symétrique de « autour » par rapport à « centre » : 2·centre − autour. */
    private static double[] symetrique(Point autour, Point centre) {
        return new double[] {2 * centre.x() - autour.x(), 2 * centre.y() - autour.y()};
    }

    private static double[] xy(Point p) {
        return new double[] {p.x(), p.y()};
    }

    /** La courbe peut légèrement dépasser du cadre près des bords : on la ramène entre 0 et 1. */
    static Point borne(double[] xy) {
        return new Point(Math.max(0, Math.min(1, xy[0])), Math.max(0, Math.min(1, xy[1])));
    }
}
