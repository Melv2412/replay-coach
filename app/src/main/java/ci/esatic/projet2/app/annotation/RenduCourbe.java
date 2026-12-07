package ci.esatic.projet2.app.annotation;

import java.util.List;

import ci.esatic.projet2.core.calcul.SplineCatmullRom;
import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Point;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Courbe lisse passant par les points de contrôle (spline de Catmull-Rom). */
public class RenduCourbe implements RenduAnnotation {

    private static final int FINESSE = 16;

    @Override
    public void dessiner(GraphicsContext g, Annotation a, List<Point> points, double largeur, double hauteur) {
        List<Point> courbe = SplineCatmullRom.echantillonner(points, FINESSE);
        if (courbe.size() < 2) {
            new RenduPoints().dessiner(g, a, points, largeur, hauteur); // un seul point : on l'affiche quand même
            return;
        }
        g.setStroke(Color.web(a.getCouleur()));
        g.setLineWidth(a.getEpaisseur());
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        g.beginPath();
        g.moveTo(courbe.get(0).x() * largeur, courbe.get(0).y() * hauteur);
        for (int i = 1; i < courbe.size(); i++) {
            g.lineTo(courbe.get(i).x() * largeur, courbe.get(i).y() * hauteur);
        }
        g.stroke();
    }
}
