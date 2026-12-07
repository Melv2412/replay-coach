package ci.esatic.projet2.app.navigation;

import javafx.scene.Parent;

/** Un écran de l'application. */
public interface Ecran {

    /** Le contenu à afficher. */
    Parent vue();

    /** Appelé quand l'écran redevient visible (par exemple au retour depuis un autre écran). */
    default void quandAffiche() {
    }

    /**
     * Appelé avant de quitter l'écran. Renvoie false pour rester (par exemple si l'utilisateur annule
     * à la question « enregistrer les modifications ? »).
     */
    default boolean peutQuitter() {
        return true;
    }

    /** Libère les ressources (lecteurs vidéo…) quand l'écran est retiré définitivement. */
    default void fermer() {
    }
}
