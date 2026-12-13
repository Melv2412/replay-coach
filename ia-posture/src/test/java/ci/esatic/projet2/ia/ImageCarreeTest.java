package ci.esatic.projet2.ia;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.core.modele.Point;

class ImageCarreeTest {

    private static final int BLANC = 0xFFFFFFFF;

    @Test
    void imagePaysageCentreeAvecBandesNoiresEnHautEtEnBas() {
        int[] argb = new int[4 * 2];
        Arrays.fill(argb, BLANC);
        int[] rgb = new ImageCarree(4, 2).versEntreeModele(argb, 4);
        // ligne 0 et ligne 3 : bandes noires ; lignes 1 et 2 : l'image
        for (int i = 0; i < 4; i++) {
            assertEquals(0, rgb[(0 * 4 + i) * 3]);
            assertEquals(255, rgb[(1 * 4 + i) * 3]);
            assertEquals(255, rgb[(2 * 4 + i) * 3]);
            assertEquals(0, rgb[(3 * 4 + i) * 3]);
        }
    }

    @Test
    void lesCanauxSontDansLOrdreRougeVertBleu() {
        int[] rgb = new ImageCarree(1, 1).versEntreeModele(new int[] {0xFF102030}, 2);
        assertArrayEquals(new int[] {0x10, 0x20, 0x30}, Arrays.copyOfRange(rgb, 0, 3));
    }

    @Test
    void leRetourVersLImageRetireLesBandes() {
        ImageCarree c = new ImageCarree(1280, 720); // carré de 1280, bandes de 280 en haut et en bas
        assertEquals(new Point(0.5, 0.5), c.versImage(0.5, 0.5));
        Point hautGauche = c.versImage(0, 280.0 / 1280);
        assertEquals(0, hautGauche.x(), 1e-9);
        assertEquals(0, hautGauche.y(), 1e-9);
        Point basDroit = c.versImage(1, 1000.0 / 1280);
        assertEquals(1, basDroit.x(), 1e-9);
        assertEquals(1, basDroit.y(), 1e-9);
    }

    @Test
    void unPointDansUneBandeEstRameneSurLeBordDeLImage() {
        Point p = new ImageCarree(1280, 720).versImage(0.5, 0.01);
        assertEquals(0, p.y(), 1e-9);
    }

    @Test
    void tailleIncoherenteRefusee() {
        ImageCarree c = new ImageCarree(4, 2);
        assertThrows(IllegalArgumentException.class, () -> c.versEntreeModele(new int[5], 4));
        assertThrows(IllegalArgumentException.class, () -> new ImageCarree(0, 10));
    }
}
