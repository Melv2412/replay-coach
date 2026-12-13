package ci.esatic.projet2.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.core.modele.Point;

class PostureTest {

    /** Chaque articulation placée en (ordinal / 20, 0.5) avec la même confiance. */
    private static Posture posture(double confiance) {
        Map<Articulation, Posture.PointCle> m = new EnumMap<>(Articulation.class);
        for (Articulation a : Articulation.values()) {
            m.put(a, new Posture.PointCle(new Point(a.ordinal() / 20.0, 0.5), confiance));
        }
        return new Posture(m);
    }

    @Test
    void chaineRenvoyeeDansLOrdreEpauleCoudePoignet() {
        List<Point> bras = posture(0.6).points(Chaine.BRAS_DROIT, Posture.SEUIL_PAR_DEFAUT).orElseThrow();
        assertEquals(List.of(
                new Point(Articulation.EPAULE_DROITE.ordinal() / 20.0, 0.5),
                new Point(Articulation.COUDE_DROIT.ordinal() / 20.0, 0.5),
                new Point(Articulation.POIGNET_DROIT.ordinal() / 20.0, 0.5)), bras);
    }

    @Test
    void confianceTropFaibleAucuneProposition() {
        assertTrue(posture(0.1).points(Chaine.BRAS_DROIT, Posture.SEUIL_PAR_DEFAUT).isEmpty());
    }

    @Test
    void postureDetecteeDansUnZoomRameneeALImageEntiere() {
        // zone = quart droit en bas de l'image ; le point (0.5, 0.5) de la zone est au centre de ce quart
        Posture p = posture(0.6).dansZone(0.5, 0.5, 0.5, 0.5);
        Point epaule = p.get(Articulation.EPAULE_DROITE).position();
        assertEquals(0.5 + Articulation.EPAULE_DROITE.ordinal() / 20.0 * 0.5, epaule.x(), 1e-9);
        assertEquals(0.75, epaule.y(), 1e-9);
        assertEquals(0.6, p.get(Articulation.EPAULE_DROITE).confiance(), 1e-9);
    }

    @Test
    void postureIncompleteRefusee() {
        assertThrows(IllegalArgumentException.class, () -> new Posture(new EnumMap<>(Articulation.class)));
    }
}
