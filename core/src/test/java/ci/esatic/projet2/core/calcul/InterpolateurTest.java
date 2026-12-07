package ci.esatic.projet2.core.calcul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.TypeAnnotation;

class InterpolateurTest {

    private static final double PRECISION = 1e-9;

    /** Un seul point qui va de (0,0) à t=1000 à (1,1) à t=3000, puis revient à (0,1) à t=5000. */
    private static Annotation trajet() {
        Annotation a = new Annotation(TypeAnnotation.POINT, "#FF0000", 4, 0, 6000);
        a.ajouterImageCle(new ImageCle(1000, List.of(new Point(0, 0))));
        a.ajouterImageCle(new ImageCle(3000, List.of(new Point(1, 1))));
        a.ajouterImageCle(new ImageCle(5000, List.of(new Point(0, 1))));
        return a;
    }

    private static Point point(Annotation a, long t, ModeInterpolation mode) {
        return Interpolateur.pointsA(a, t, mode).orElseThrow().get(0);
    }

    @Test
    void lineaireAuMilieuDeDeuxImagesCles() {
        Point p = point(trajet(), 2000, ModeInterpolation.LINEAIRE);
        assertEquals(0.5, p.x(), PRECISION);
        assertEquals(0.5, p.y(), PRECISION);

        Point q = point(trajet(), 1500, ModeInterpolation.LINEAIRE);
        assertEquals(0.25, q.x(), PRECISION);
    }

    @Test
    void avantLaPremiereEtApresLaDerniereImageCle() {
        assertEquals(new Point(0, 0), point(trajet(), 0, ModeInterpolation.LINEAIRE));
        assertEquals(new Point(0, 1), point(trajet(), 5800, ModeInterpolation.LISSE));
    }

    @Test
    void lesDeuxModesPassentExactementParLesImagesCles() {
        for (ModeInterpolation mode : ModeInterpolation.values()) {
            assertEquals(new Point(0, 0), point(trajet(), 1000, mode));
            assertEquals(new Point(1, 1), point(trajet(), 3000, mode));
            assertEquals(new Point(0, 1), point(trajet(), 5000, mode));
        }
    }

    @Test
    void leModeLisseEstContinuEtDifferentDuLineaire() {
        Annotation a = trajet();
        Point precedent = point(a, 1000, ModeInterpolation.LISSE);
        for (long t = 1010; t <= 5000; t += 10) {
            Point p = point(a, t, ModeInterpolation.LISSE);
            assertTrue(Math.hypot(p.x() - precedent.x(), p.y() - precedent.y()) < 0.03, "saut à t=" + t);
            precedent = p;
        }
        Point lisse = point(a, 3500, ModeInterpolation.LISSE);
        Point lineaire = point(a, 3500, ModeInterpolation.LINEAIRE);
        assertTrue(Math.abs(lisse.x() - lineaire.x()) + Math.abs(lisse.y() - lineaire.y()) > 1e-3);
    }

    @Test
    void invisibleEnDehorsDeSonIntervalleOuSansImageCle() {
        Annotation a = trajet();
        a.definirIntervalle(1000, 4000);
        assertTrue(Interpolateur.pointsA(a, 999, ModeInterpolation.LINEAIRE).isEmpty());
        assertTrue(Interpolateur.pointsA(a, 4001, ModeInterpolation.LINEAIRE).isEmpty());

        Annotation vide = new Annotation(TypeAnnotation.COURBE, "#FF0000", 2, 0, 1000);
        assertTrue(Interpolateur.pointsA(vide, 500, ModeInterpolation.LINEAIRE).isEmpty());
    }

    @Test
    void uneSeuleImageCleDonneUneAnnotationImmobile() {
        Annotation fixe = new Annotation(TypeAnnotation.COURBE, "#FF0000", 2, 0, 9000);
        List<Point> pts = List.of(new Point(0.1, 0.1), new Point(0.5, 0.9));
        fixe.ajouterImageCle(new ImageCle(0, pts));
        assertEquals(pts, Interpolateur.pointsA(fixe, 7000, ModeInterpolation.LISSE).orElseThrow());
    }

    @Test
    void desImagesClesAvecUnNombreDePointsDifferent() {
        Annotation a = new Annotation(TypeAnnotation.COURBE, "#FF0000", 2, 0, 2000);
        a.ajouterImageCle(new ImageCle(0, List.of(new Point(0, 0), new Point(1, 0))));
        a.ajouterImageCle(new ImageCle(2000, List.of(new Point(0, 1), new Point(0.5, 1), new Point(1, 1))));

        List<Point> milieu = Interpolateur.pointsA(a, 1000, ModeInterpolation.LINEAIRE).orElseThrow();
        assertEquals(3, milieu.size());
        assertEquals(0.5, milieu.get(1).x(), PRECISION);
        assertEquals(0.5, milieu.get(1).y(), PRECISION);
    }

    @Test
    void reechantillonnerRepartitLesPointsLeLongDuTrace() {
        List<Point> r = Interpolateur.reechantillonner(List.of(new Point(0, 0), new Point(1, 0)), 5);
        assertEquals(5, r.size());
        assertEquals(0.25, r.get(1).x(), PRECISION);
        assertEquals(new Point(1, 0), r.get(4));
    }
}
