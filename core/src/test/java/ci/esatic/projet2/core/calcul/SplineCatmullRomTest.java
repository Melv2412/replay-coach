package ci.esatic.projet2.core.calcul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.core.modele.Point;

class SplineCatmullRomTest {

    private static final List<Point> ARC = List.of(
            new Point(0.1, 0.8), new Point(0.3, 0.4), new Point(0.6, 0.3), new Point(0.9, 0.6));

    @Test
    void laCourbePasseExactementParChaquePointDeControle() {
        int finesse = 10;
        List<Point> courbe = SplineCatmullRom.echantillonner(ARC, finesse);
        assertEquals((ARC.size() - 1) * finesse + 1, courbe.size());
        for (int i = 0; i < ARC.size(); i++) {
            assertEquals(ARC.get(i), courbe.get(i * finesse), "point de contrôle " + i);
        }
    }

    @Test
    void laCourbeEstContinueSansSautBrusque() {
        List<Point> courbe = SplineCatmullRom.echantillonner(ARC, 20);
        for (int i = 1; i < courbe.size(); i++) {
            double pas = Math.hypot(courbe.get(i).x() - courbe.get(i - 1).x(), courbe.get(i).y() - courbe.get(i - 1).y());
            assertTrue(pas < 0.05, "saut trop grand entre deux points consécutifs : " + pas);
        }
    }

    @Test
    void deuxPointsDonnentUneLigneDroite() {
        List<Point> courbe = SplineCatmullRom.echantillonner(List.of(new Point(0, 0), new Point(1, 1)), 4);
        for (Point p : courbe) {
            assertEquals(p.x(), p.y(), 1e-9);
        }
    }

    @Test
    void casLimites() {
        assertTrue(SplineCatmullRom.echantillonner(List.of(), 5).isEmpty());
        assertEquals(List.of(new Point(0.5, 0.5)), SplineCatmullRom.echantillonner(List.of(new Point(0.5, 0.5)), 5));
        assertThrows(IllegalArgumentException.class, () -> SplineCatmullRom.echantillonner(ARC, 0));
    }

    @Test
    void deuxPointsConfondusNeProvoquentPasDErreur() {
        List<Point> courbe = SplineCatmullRom.echantillonner(
                List.of(new Point(0.2, 0.2), new Point(0.2, 0.2), new Point(0.8, 0.8)), 8);
        courbe.forEach(p -> assertTrue(!Double.isNaN(p.x()) && !Double.isNaN(p.y())));
    }

    @Test
    void laCourbeResteDansLeCadre() {
        List<Point> pres = List.of(new Point(0, 0), new Point(1, 0.02), new Point(0, 0.04), new Point(1, 0));
        for (Point p : SplineCatmullRom.echantillonner(pres, 30)) {
            assertTrue(p.x() >= 0 && p.x() <= 1 && p.y() >= 0 && p.y() <= 1);
        }
    }
}
