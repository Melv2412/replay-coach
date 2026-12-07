package ci.esatic.projet2.app.lecteur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.core.modele.SourceMarqueur;
import ci.esatic.projet2.core.modele.TypeAnnotation;
import ci.esatic.projet2.core.modele.TypeMedia;
import ci.esatic.projet2.persistence.BaseDeDonnees;
import ci.esatic.projet2.persistence.ProjetDepot;

class SauvegardeAnnotationsTest {

    @Test
    void ajoutModificationEtSuppressionDAnnotationsEtDeMarqueurs() {
        try (BaseDeDonnees base = BaseDeDonnees.enMemoire()) {
            ProjetDepot depot = new ProjetDepot(base);
            Projet p = new Projet("Tir", "Basket", "");
            Section s = new Section("Lâcher", "");
            Media video = new Media(TypeMedia.VIDEO, "tir.mp4");
            s.ajouterMedia(video);
            p.ajouterSection(s);
            depot.enregistrerNouveau(p);

            // 1er enregistrement : 1 annotation, 2 marqueurs
            Annotation courbe = new Annotation(TypeAnnotation.COURBE, "#FF0000", 3, 0, 5000);
            courbe.ajouterImageCle(new ImageCle(0, List.of(new Point(0.1, 0.1), new Point(0.5, 0.5))));
            Marqueur impulsion = new Marqueur(1500, "Impulsion", SourceMarqueur.MANUEL);
            Marqueur lacher = new Marqueur(2100, "Lâcher", SourceMarqueur.MANUEL);
            SauvegardeAnnotations.enregistrer(base, depot, video, List.of(courbe), List.of(),
                    List.of(impulsion, lacher), List.of(), 23000L);

            assertEquals(1, depot.annotations().listerParMedia(video.getId()).size());
            assertEquals(2, depot.marqueurs().listerParMedia(video.getId()).size());
            assertEquals(23000L, depot.medias().listerParSection(s.getId()).get(0).getDureeMs());

            // 2e enregistrement : marqueur renommé, un autre supprimé, annotation supprimée
            impulsion.setLibelle("Saut");
            SauvegardeAnnotations.enregistrer(base, depot, video, List.of(), List.of(courbe),
                    List.of(impulsion), List.of(lacher), 23000L);

            assertEquals(0, depot.annotations().listerParMedia(video.getId()).size());
            List<Marqueur> restants = depot.marqueurs().listerParMedia(video.getId());
            assertEquals(1, restants.size());
            assertEquals("Saut", restants.get(0).getLibelle());
        }
    }
}
