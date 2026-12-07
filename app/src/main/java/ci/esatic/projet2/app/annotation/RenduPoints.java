package ci.esatic.projet2.app.annotation;

import java.util.List;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Point;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Points colorés (par exemple un point sur le coude, un sur le poignet). */
public class RenduPoints implements RenduAnnotation {

    @Override
    public void dessiner(GraphicsContext g, Annotation a, List<Point> points, double largeur, double hauteur) {
        double r = Math.max(4, a.getEpaisseur() * 1.6);
        g.setFill(Color.web(a.getCouleur()));
        g.setStroke(Color.WHITE);
        g.setLineWidth(1.5);
        for (Point p : points) {
            double x = p.x() * largeur;
            double y = p.y() * hauteur;
            g.fillOval(x - r, y - r, 2 * r, 2 * r);
            g.strokeOval(x - r, y - r, 2 * r, 2 * r);
        }
    }
}
