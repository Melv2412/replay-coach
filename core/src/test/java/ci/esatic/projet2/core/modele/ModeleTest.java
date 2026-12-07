package ci.esatic.projet2.core.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ModeleTest {

    @Test
    void unPointDoitEtreEnCoordonneesRelatives() {
        new Point(0, 0);
        new Point(1, 1);
        assertThrows(IllegalArgumentException.class, () -> new Point(1.2, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new Point(-0.1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new Point(Double.NaN, 0.5));
    }

    @Test
    void lesImagesClesSontTrieesEtRemplaceesAuMemeInstant() {
        Annotation a = new Annotation(TypeAnnotation.COURBE, "#00ff00", 2, 0, 5000);
        a.ajouterImageCle(new ImageCle(3000, List.of(new Point(0.3, 0.3))));
        a.ajouterImageCle(new ImageCle(1000, List.of(new Point(0.1, 0.1))));
        a.ajouterImageCle(new ImageCle(3000, List.of(new Point(0.9, 0.9)))); // remplace celle de 3000

        assertEquals(2, a.getImagesCles().size());
        assertEquals(1000, a.getImagesCles().get(0).getTempsMs());
        assertEquals(0.9, a.getImagesCles().get(1).getPoints().get(0).x());
        assertEquals("#00FF00", a.getCouleur());
    }

    @Test
    void uneAnnotationEstVisibleDansSonIntervalle() {
        Annotation a = new Annotation(TypeAnnotation.POINT, "#FF0000", 4, 1000, 2000);
        assertFalse(a.estVisibleA(999));
        assertTrue(a.estVisibleA(1000));
        assertTrue(a.estVisibleA(2000));
        assertFalse(a.estVisibleA(2001));
    }

    @Test
    void lesValeursInvalidesSontRefusees() {
        assertThrows(IllegalArgumentException.class, () -> new Projet(" ", "Basket", ""));
        assertThrows(IllegalArgumentException.class, () -> new Section("", ""));
        assertThrows(IllegalArgumentException.class, () -> new Media(TypeMedia.VIDEO, ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Annotation(TypeAnnotation.COURBE, "rouge", 2, 0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new Annotation(TypeAnnotation.COURBE, "#FF0000", 2, 500, 100));
        assertThrows(IllegalArgumentException.class, () -> new Marqueur(-1, "x", SourceMarqueur.MANUEL));
    }

    @Test
    void lOrdreDesSectionsEtDesMediasEstGere() {
        Projet p = new Projet("Tir", "Basket", "");
        Section s1 = new Section("Pieds", "");
        Section s2 = new Section("Saut", "");
        p.ajouterSection(s1);
        p.ajouterSection(s2);
        assertEquals(0, s1.getOrdre());
        assertEquals(1, s2.getOrdre());

        p.getSections().remove(0);
        p.renumeroterSections();
        assertEquals(0, s2.getOrdre());

        s2.ajouterMedia(new Media(TypeMedia.IMAGE, "a.png"));
        s2.ajouterMedia(new Media(TypeMedia.VIDEO, "b.mp4"));
        assertEquals(1, s2.getMedias().get(1).getOrdre());
    }

    @Test
    void lesMarqueursSontTriesParTemps() {
        Media m = new Media(TypeMedia.VIDEO, "tir.mp4");
        m.ajouterMarqueur(new Marqueur(3000, "Lâcher", SourceMarqueur.MANUEL));
        m.ajouterMarqueur(new Marqueur(1000, "Préparation", SourceMarqueur.BOUTON));
        assertEquals("Préparation", m.getMarqueurs().get(0).getLibelle());
    }
}
