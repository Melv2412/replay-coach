package ci.esatic.projet2.ia;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Le vrai modèle, sur une image du kit de démonstration et sur une image vide. */
class DetecteurMoveNetTest {

    private static DetecteurMoveNet detecteur;

    @BeforeAll
    static void charger() {
        detecteur = DetecteurMoveNet.charger();
    }

    @AfterAll
    static void fermer() {
        detecteur.close();
    }

    private static Posture detecter(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        return detecteur.detecter(image.getRGB(0, 0, w, h, null, 0, w), w, h);
    }

    @Test
    void trouveLeJoueurSurUneImageDuKitDeDemo() throws Exception {
        Posture p = detecter(ImageIO.read(new File("../demo/images/1-preparation.png")));

        assertTrue(p.points(Chaine.BRAS_DROIT, Posture.SEUIL_PAR_DEFAUT).isPresent(), "bras droit non proposé");
        // le joueur est debout : épaules au-dessus des hanches, hanches au-dessus des chevilles
        double epaule = p.get(Articulation.EPAULE_DROITE).position().y();
        double hanche = p.get(Articulation.HANCHE_DROITE).position().y();
        double cheville = p.get(Articulation.CHEVILLE_DROITE).position().y();
        assertTrue(epaule < hanche && hanche < cheville, epaule + " / " + hanche + " / " + cheville);
        // il se tient dans la moitié gauche de l'image (le panier est à droite)
        double x = p.get(Articulation.EPAULE_DROITE).position().x();
        assertTrue(x > 0.2 && x < 0.5, "x = " + x);
    }

    @Test
    void imageVideAucuneProposition() {
        Posture p = detecter(new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB));
        for (Chaine c : Chaine.values()) {
            assertTrue(p.points(c, Posture.SEUIL_PAR_DEFAUT).isEmpty(), c + " proposée sur une image noire");
        }
    }

    @Test
    void assezRapidePourUnClic() {
        BufferedImage image = new BufferedImage(800, 450, BufferedImage.TYPE_INT_RGB);
        detecter(image); // préchauffage
        long debut = System.nanoTime();
        detecter(image);
        long ms = (System.nanoTime() - debut) / 1_000_000;
        assertTrue(ms < 1000, "détection en " + ms + " ms");
    }
}
