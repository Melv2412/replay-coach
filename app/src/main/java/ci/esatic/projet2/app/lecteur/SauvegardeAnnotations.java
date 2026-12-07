package ci.esatic.projet2.app.lecteur;

import java.util.List;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.persistence.BaseDeDonnees;
import ci.esatic.projet2.persistence.ProjetDepot;

/**
 * Enregistre en une seule transaction les annotations et les marqueurs d'un média telles qu'elles sont dans le lecteur :
 * suppressions, ajouts et modifications. Appelée depuis un thread de travail.
 */
public final class SauvegardeAnnotations {

    private SauvegardeAnnotations() {
    }

    /**
     * @param annotations état actuel (copié depuis le lecteur sur le thread JavaFX)
     * @param supprimees  annotations déjà en base retirées par l'utilisateur
     * @param dureeMs     durée connue de la vidéo, ou null
     */
    public static void enregistrer(BaseDeDonnees base, ProjetDepot depot, Media media,
            List<Annotation> annotations, List<Annotation> supprimees, Long dureeMs) {
        enregistrer(base, depot, media, annotations, supprimees, List.of(), List.of(), dureeMs);
    }

    /** Version complète, avec les marqueurs. */
    public static void enregistrer(BaseDeDonnees base, ProjetDepot depot, Media media,
            List<Annotation> annotations, List<Annotation> supprimees,
            List<Marqueur> marqueurs, List<Marqueur> marqueursSupprimes, Long dureeMs) {
        base.transaction(c -> {
            for (Marqueur m : marqueursSupprimes) {
                depot.marqueurs().supprimer(m.getId());
            }
            for (Marqueur m : marqueurs) {
                if (m.getId() == null) {
                    depot.marqueurs().inserer(m, media.getId());
                } else {
                    depot.marqueurs().mettreAJour(m);
                }
            }
            for (Annotation a : supprimees) {
                depot.annotations().supprimer(a.getId());
            }
            for (Annotation a : annotations) {
                if (a.getId() == null) {
                    depot.annotations().inserer(a, media.getId());
                } else {
                    depot.annotations().mettreAJour(a);
                }
            }
            if (dureeMs != null && !dureeMs.equals(media.getDureeMs())) {
                media.setDureeMs(dureeMs);
                depot.medias().mettreAJour(media);
            }
            return null;
        });
    }
}
