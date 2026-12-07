package ci.esatic.projet2.app.lecteur;

import java.io.File;
import java.util.List;
import java.util.Optional;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Marqueur;
import javafx.beans.property.BooleanProperty;
import javafx.scene.layout.Region;

/**
 * Ce que l'écran d'annotation attend d'un éditeur, que le média soit une vidéo
 * ({@link LecteurAnnoteVue}) ou une image fixe ({@link AnnotateurImageVue}).
 */
public interface EditeurAnnotations {

    /** Le composant graphique à afficher. */
    Region vue();

    void charger(File fichier, List<Annotation> existantes);

    List<Annotation> getAnnotations();

    List<Annotation> getAnnotationsSupprimees();

    BooleanProperty modifieProperty();

    void marquerEnregistre();

    /** Active ou non les outils d'édition (désactivés en mode apprenant). */
    void setEditionActive(boolean active);

    /** Durée connue du média (vidéo), sinon vide. */
    default Optional<Long> dureeConnueMs() {
        return Optional.empty();
    }

    /** Charge les marqueurs du média (vidéo uniquement ; ignoré pour une image). */
    default void chargerMarqueurs(List<Marqueur> marqueurs) {
    }

    default List<Marqueur> getMarqueurs() {
        return List.of();
    }

    /** Marqueurs déjà en base retirés par l'utilisateur depuis le dernier enregistrement. */
    default List<Marqueur> getMarqueursSupprimes() {
        return List.of();
    }

    /** Libère les ressources (lecteur vidéo, fenêtres de zoom). */
    default void fermer() {
    }
}
