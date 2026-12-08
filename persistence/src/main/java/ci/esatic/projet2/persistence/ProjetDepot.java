package ci.esatic.projet2.persistence;

import java.util.List;
import java.util.Optional;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.persistence.dao.AnnotationDao;
import ci.esatic.projet2.persistence.dao.LienCapteurDao;
import ci.esatic.projet2.persistence.dao.MarqueurDao;
import ci.esatic.projet2.persistence.dao.MediaDao;
import ci.esatic.projet2.persistence.dao.ProjetDao;
import ci.esatic.projet2.persistence.dao.SectionDao;

/**
 * Point d'entrée de la persistance pour l'application.
 * Il regroupe les DAO et gère un projet ENTIER (sections, médias, annotations, marqueurs).
 *
 * Exemple :
 * <pre>
 * try (BaseDeDonnees base = BaseDeDonnees.ouvrir(Path.of("donnees/projet2.db"))) {
 *     ProjetDepot depot = new ProjetDepot(base);
 *     Projet p = new Projet("Tir en suspension", "Basket", "");
 *     depot.enregistrerNouveau(p);
 *     Projet relu = depot.chargerComplet(p.getId()).orElseThrow();
 * }
 * </pre>
 */
public class ProjetDepot {

    private final BaseDeDonnees base;
    private final ProjetDao projets;
    private final SectionDao sections;
    private final MediaDao medias;
    private final AnnotationDao annotations;
    private final MarqueurDao marqueurs;
    private final LienCapteurDao liensCapteur;

    public ProjetDepot(BaseDeDonnees base) {
        this.base = base;
        this.projets = new ProjetDao(base);
        this.sections = new SectionDao(base);
        this.medias = new MediaDao(base);
        this.annotations = new AnnotationDao(base);
        this.marqueurs = new MarqueurDao(base);
        this.liensCapteur = new LienCapteurDao(base);
    }

    /** Liste des projets pour l'écran d'accueil (sans leur contenu). */
    public List<Projet> listerProjets() {
        return projets.listerTous();
    }

    /** Charge un projet avec tout son contenu. */
    public Optional<Projet> chargerComplet(long projetId) {
        return base.transaction(c -> {
            Optional<Projet> trouve = projets.trouverParId(projetId);
            trouve.ifPresent(projet -> {
                for (Section s : sections.listerParProjet(projetId)) {
                    for (Media m : medias.listerParSection(s.getId())) {
                        m.setAnnotations(annotations.listerParMedia(m.getId()));
                        m.setMarqueurs(marqueurs.listerParMedia(m.getId()));
                        s.getMedias().add(m);
                    }
                    projet.getSections().add(s);
                }
            });
            return trouve;
        });
    }

    /**
     * Insère un projet NOUVEAU avec tout son contenu, en une seule transaction.
     * Les identifiants sont attribués à chaque objet. Utilisé à la création et à l'import JSON.
     */
    public Projet enregistrerNouveau(Projet projet) {
        if (projet.getId() != null) {
            throw new IllegalArgumentException("Ce projet a déjà un identifiant : utiliser les DAO pour le modifier.");
        }
        return base.transaction(c -> {
            projets.inserer(projet);
            projet.renumeroterSections();
            for (Section s : projet.getSections()) {
                sections.inserer(s, projet.getId());
                for (int i = 0; i < s.getMedias().size(); i++) {
                    Media m = s.getMedias().get(i);
                    m.setOrdre(i);
                    medias.inserer(m, s.getId());
                    for (Annotation a : m.getAnnotations()) {
                        annotations.inserer(a, m.getId());
                    }
                    for (Marqueur mq : m.getMarqueurs()) {
                        marqueurs.inserer(mq, m.getId());
                    }
                }
            }
            return projet;
        });
    }

    public boolean supprimerProjet(long projetId) {
        return projets.supprimer(projetId);
    }

    // Accès direct aux DAO pour les modifications fines depuis l'interface.
    public ProjetDao projets() { return projets; }
    public SectionDao sections() { return sections; }
    public MediaDao medias() { return medias; }
    public AnnotationDao annotations() { return annotations; }
    public MarqueurDao marqueurs() { return marqueurs; }
    public LienCapteurDao liensCapteur() { return liensCapteur; }
}
