package ci.esatic.projet2.ia;

/**
 * Détecte la posture d'une personne sur une image.
 *
 * L'application ne connaît que cette interface : on peut changer de modèle (MoveNet Thunder,
 * MediaPipe…) sans toucher à l'interface graphique.
 */
public interface DetecteurPosture extends AutoCloseable {

    /**
     * @param argb    pixels ARGB, une ligne après l'autre (format de JavaFX et de java.awt)
     * @param largeur largeur de l'image en pixels
     * @param hauteur hauteur de l'image en pixels
     */
    Posture detecter(int[] argb, int largeur, int hauteur);

    @Override
    void close();
}
