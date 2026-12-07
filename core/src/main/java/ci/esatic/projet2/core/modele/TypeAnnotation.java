package ci.esatic.projet2.core.modele;

/**
 * Type d'annotation dessinée sur une image ou une vidéo.
 * Point d'extension : ajouter un type ici, puis son rendu dans le module app (étape 8).
 */
public enum TypeAnnotation {
    /** Un ou plusieurs points colorés. */
    POINT,
    /** Une courbe lisse (spline) passant par des points de contrôle. */
    COURBE
}
