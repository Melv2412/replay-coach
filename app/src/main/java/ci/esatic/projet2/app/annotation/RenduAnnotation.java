package ci.esatic.projet2.app.annotation;

import java.util.List;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Point;
import javafx.scene.canvas.GraphicsContext;

/**
 * Façon de dessiner un type d'annotation.
 * POINT D'EXTENSION (exigence BNF-02) : pour un nouveau type (flèche, angle…),
 * on écrit une classe qui implémente cette interface et on l'enregistre dans {@link Rendus}.
 */
public interface RenduAnnotation {

    /**
     * @param points  points de contrôle à l'instant affiché, en coordonnées relatives (0..1)
     * @param largeur largeur affichée de l'image, en pixels
     * @param hauteur hauteur affichée de l'image, en pixels
     */
    void dessiner(GraphicsContext g, Annotation annotation, List<Point> points, double largeur, double hauteur);
}
