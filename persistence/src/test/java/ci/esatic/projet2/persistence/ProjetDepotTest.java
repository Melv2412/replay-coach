package ci.esatic.projet2.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.LienCapteur;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.core.modele.SourceMarqueur;
import ci.esatic.projet2.core.modele.TypeAnnotation;
import ci.esatic.projet2.core.modele.TypeMedia;

class ProjetDepotTest {

    private BaseDeDonnees base;
    private ProjetDepot depot;

    @BeforeEach
    void ouvrir() {
        base = BaseDeDonnees.enMemoire();
        depot = new ProjetDepot(base);
    }

    @AfterEach
    void fermer() {
        base.close();
    }

    /** Projet d'exemple : 1 section, 1 vidéo, 1 courbe à 2 images clés, 2 marqueurs. */
    static Projet exemple() {
        Projet p = new Projet("Tir en suspension", "Basket", "Module de démo");
        Section s = new Section("Le lâcher", "<p>Casser le poignet.</p>");
        Media video = new Media(TypeMedia.VIDEO, "C:/videos/tir.mp4");
        video.setDureeMs(23283L);
        Annotation courbe = new Annotation(TypeAnnotation.COURBE, "#FF3B30", 3, 0, 4000);
        courbe.ajouterImageCle(new ImageCle(0, List.of(new Point(0.2, 0.8), new Point(0.3, 0.5))));
        courbe.ajouterImageCle(new ImageCle(2000, List.of(new Point(0.25, 0.7), new Point(0.4, 0.3))));
        video.ajouterAnnotation(courbe);
        video.ajouterMarqueur(new Marqueur(1500, "Impulsion", SourceMarqueur.MANUEL));
        video.ajouterMarqueur(new Marqueur(2100, "Lâcher", SourceMarqueur.BOUTON));
        s.ajouterMedia(video);
        s.ajouterMedia(new Media(TypeMedia.IMAGE, "C:/images/position.png"));
        p.ajouterSection(s);
        p.ajouterSection(new Section("Les pieds", ""));
        return p;
    }

    @Test
    void creerRelireModifierSupprimerUnProjet() {
        Projet p = depot.projets().inserer(new Projet("Crawl", "Natation", ""));
        assertNotNull(p.getId());

        Projet lu = depot.projets().trouverParId(p.getId()).orElseThrow();
        assertEquals("Crawl", lu.getNom());

        lu.setNom("Crawl débutant");
        depot.projets().mettreAJour(lu);
        assertEquals("Crawl débutant", depot.projets().trouverParId(p.getId()).orElseThrow().getNom());

        assertEquals(1, depot.listerProjets().size());
        assertTrue(depot.supprimerProjet(p.getId()));
        assertTrue(depot.projets().trouverParId(p.getId()).isEmpty());
        assertFalse(depot.supprimerProjet(p.getId()));
    }

    @Test
    void enregistrerEtRechargerUnProjetComplet() {
        Projet original = depot.enregistrerNouveau(exemple());

        Projet relu = depot.chargerComplet(original.getId()).orElseThrow();
        assertEquals("Tir en suspension", relu.getNom());
        assertEquals(2, relu.getSections().size());
        assertEquals("Le lâcher", relu.getSections().get(0).getTitre());

        List<Media> medias = relu.getSections().get(0).getMedias();
        assertEquals(2, medias.size());
        Media video = medias.get(0);
        assertEquals(TypeMedia.VIDEO, video.getType());
        assertEquals(23283L, video.getDureeMs());
        assertEquals(null, medias.get(1).getDureeMs());

        Annotation courbe = video.getAnnotations().get(0);
        assertEquals(2, courbe.getImagesCles().size());
        assertEquals(new Point(0.4, 0.3), courbe.getImagesCles().get(1).getPoints().get(1));

        assertEquals(List.of("Impulsion", "Lâcher"),
                video.getMarqueurs().stream().map(Marqueur::getLibelle).toList());
        assertEquals(SourceMarqueur.BOUTON, video.getMarqueurs().get(1).getSource());
    }

    @Test
    void supprimerUnProjetSupprimeToutSonContenu() {
        Projet p = depot.enregistrerNouveau(exemple());
        long sectionId = p.getSections().get(0).getId();
        long mediaId = p.getSections().get(0).getMedias().get(0).getId();

        depot.supprimerProjet(p.getId());

        assertTrue(depot.sections().listerParProjet(p.getId()).isEmpty());
        assertTrue(depot.medias().listerParSection(sectionId).isEmpty());
        assertTrue(depot.annotations().listerParMedia(mediaId).isEmpty());
        assertTrue(depot.marqueurs().listerParMedia(mediaId).isEmpty());
    }

    @Test
    void modifierUneAnnotationRemplaceSesImagesCles() {
        Projet p = depot.enregistrerNouveau(exemple());
        Media video = p.getSections().get(0).getMedias().get(0);
        Annotation a = video.getAnnotations().get(0);

        a.setImagesCles(List.of(new ImageCle(500, List.of(new Point(0.5, 0.5)))));
        a.setCouleur("#0A84FF");
        depot.annotations().mettreAJour(a);

        Annotation relue = depot.annotations().listerParMedia(video.getId()).get(0);
        assertEquals("#0A84FF", relue.getCouleur());
        assertEquals(1, relue.getImagesCles().size());
        assertEquals(500, relue.getImagesCles().get(0).getTempsMs());
    }

    @Test
    void uneErreurAnnuleToutLaTransaction() {
        Projet p = exemple();
        // Section sans titre valide impossible à créer, on force donc une erreur SQL :
        // un média rattaché à une section inexistante viole la clé étrangère.
        assertThrows(PersistenceException.class,
                () -> depot.medias().inserer(new Media(TypeMedia.VIDEO, "x.mp4"), 9999));

        // Et une transaction qui échoue au milieu ne laisse rien derrière elle.
        assertThrows(PersistenceException.class, () -> base.transaction(c -> {
            depot.projets().inserer(p);
            depot.medias().inserer(new Media(TypeMedia.VIDEO, "x.mp4"), 9999);
            return null;
        }));
        assertTrue(depot.listerProjets().isEmpty());
    }

    @Test
    void retrouverUnMediaParSonChemin() {
        Projet p = depot.enregistrerNouveau(exemple());
        long id = p.getSections().get(0).getMedias().get(0).getId();
        assertEquals(id, depot.medias().trouverParChemin("C:/videos/tir.mp4").orElseThrow().getId());
        assertTrue(depot.medias().trouverParChemin("inconnu.mp4").isEmpty());
    }

    @Test
    void toucherParMediaMetAJourLaDateDuProjet() throws Exception {
        Projet p = depot.enregistrerNouveau(exemple());
        var avant = depot.projets().trouverParId(p.getId()).orElseThrow().getModifieLe();
        Thread.sleep(5);
        depot.projets().toucherParMedia(p.getSections().get(0).getMedias().get(0).getId());
        var apres = depot.projets().trouverParId(p.getId()).orElseThrow().getModifieLe();
        assertTrue(apres.isAfter(avant));
    }

    @Test
    void lienCapteurCreeRemplaceEtSupprimeAvecLaVideo() {
        Projet p = depot.enregistrerNouveau(exemple());
        long mediaId = p.getSections().get(0).getMedias().get(0).getId();
        assertTrue(depot.liensCapteur().trouver(mediaId).isEmpty());

        depot.liensCapteur().enregistrer(new LienCapteur(mediaId, 7, -12_700));
        depot.liensCapteur().enregistrer(new LienCapteur(mediaId, 7, -12_650)); // remplace
        assertEquals(-12_650, depot.liensCapteur().trouver(mediaId).orElseThrow().decalageMs());

        depot.supprimerProjet(p.getId()); // cascade : le lien disparaît avec la vidéo
        assertTrue(depot.liensCapteur().trouver(mediaId).isEmpty());
    }

    @Test
    void unProjetDejaEnregistreNePeutPasEtreReinsere() {
        Projet p = depot.enregistrerNouveau(exemple());
        assertThrows(IllegalArgumentException.class, () -> depot.enregistrerNouveau(p));
    }
}
