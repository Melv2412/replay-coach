package ci.esatic.projet2.app.annotation;

import java.util.List;

import ci.esatic.projet2.core.calcul.Interpolateur;
import ci.esatic.projet2.core.calcul.ModeInterpolation;
import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Point;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Calque transparent posé exactement sur l'image de la vidéo.
 * À chaque image affichée, il redessine toutes les annotations visibles à l'instant t.
 *
 * L'annotation en cours d'édition est dessinée à partir des points en cours de modification,
 * avec des poignées pour les déplacer.
 */
public class CalqueAnnotations extends Canvas {

    /** Rayon des poignées d'édition, en pixels. */
    public static final double RAYON_POIGNEE = 7;
    private static final long TOLERANCE_IMAGE_CLE_MS = 20;

    private ModeInterpolation mode = ModeInterpolation.LISSE;

    public CalqueAnnotations() {
        super(0, 0);
    }

    public void setMode(ModeInterpolation mode) {
        this.mode = mode;
    }

    public ModeInterpolation getMode() {
        return mode;
    }

    /**
     * @param annotations toutes les annotations du média
     * @param tMs         instant affiché
     * @param selection   annotation en cours d'édition (ou null)
     * @param edition     points de l'annotation sélectionnée tels qu'affichés / modifiés
     */
    public void redessiner(List<Annotation> annotations, long tMs, Annotation selection, List<Point> edition) {
        GraphicsContext g = getGraphicsContext2D();
        g.clearRect(0, 0, getWidth(), getHeight());
        dessiner(g, getWidth(), getHeight(), annotations, tMs, mode, selection, edition, true);
    }

    /**
     * Dessine les annotations dans n'importe quel GraphicsContext (calque principal ou fenêtre de zoom).
     *
     * @param w         largeur de l'image en unités du contexte (pixels affichés, ou pixels vidéo pour le zoom)
     * @param h         hauteur de l'image, dans la même unité
     * @param poignees  vrai pour afficher les poignées d'édition de l'annotation sélectionnée
     */
    public static void dessiner(GraphicsContext g, double w, double h, List<Annotation> annotations, long tMs,
            ModeInterpolation mode, Annotation selection, List<Point> edition, boolean poignees) {
        if (w <= 0 || h <= 0) {
            return;
        }
        for (Annotation a : annotations) {
            if (a == selection) {
                continue;
            }
            Interpolateur.pointsA(a, tMs, mode)
                    .ifPresent(points -> Rendus.pour(a.getType()).dessiner(g, a, points, w, h));
        }
        if (selection != null && !edition.isEmpty()) {
            Rendus.pour(selection.getType()).dessiner(g, selection, edition, w, h);
            if (poignees) {
                boolean surImageCle = selection.getImagesCles().stream()
                        .anyMatch(ic -> Math.abs(ic.getTempsMs() - tMs) <= TOLERANCE_IMAGE_CLE_MS);
                dessinerPoignees(g, edition, Color.web(selection.getCouleur()), surImageCle, w, h);
            }
        }
    }

    /** Poignée pleine = on est sur une image clé ; poignée vide = position interpolée ou non enregistrée. */
    private static void dessinerPoignees(GraphicsContext g, List<Point> points, Color couleur, boolean pleines,
            double w, double h) {
        g.setLineWidth(2);
        for (Point p : points) {
            double x = p.x() * w;
            double y = p.y() * h;
            g.setFill(pleines ? couleur : Color.WHITE);
            g.fillOval(x - RAYON_POIGNEE, y - RAYON_POIGNEE, 2 * RAYON_POIGNEE, 2 * RAYON_POIGNEE);
            g.setStroke(pleines ? Color.WHITE : couleur);
            g.strokeOval(x - RAYON_POIGNEE, y - RAYON_POIGNEE, 2 * RAYON_POIGNEE, 2 * RAYON_POIGNEE);
        }
    }

    /** Indice de la poignée sous la souris, ou -1. */
    public int poigneeSous(List<Point> points, double x, double y) {
        for (int i = points.size() - 1; i >= 0; i--) {
            Point p = points.get(i);
            if (Math.hypot(p.x() * getWidth() - x, p.y() * getHeight() - y) <= RAYON_POIGNEE + 4) {
                return i;
            }
        }
        return -1;
    }

    /** Convertit une position de souris en point relatif (borné entre 0 et 1). */
    public Point versRelatif(double x, double y) {
        double w = Math.max(getWidth(), 1);
        double h = Math.max(getHeight(), 1);
        return new Point(Math.max(0, Math.min(1, x / w)), Math.max(0, Math.min(1, y / h)));
    }

    @Override
    public boolean isResizable() {
        return false;
    }
}
