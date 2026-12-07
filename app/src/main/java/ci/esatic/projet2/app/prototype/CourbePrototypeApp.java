package ci.esatic.projet2.app.prototype;

import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.core.calcul.Interpolateur;
import ci.esatic.projet2.core.calcul.ModeInterpolation;
import ci.esatic.projet2.core.calcul.SplineCatmullRom;
import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.TypeAnnotation;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * PROTOTYPE de l'étape 7 : voir le moteur de courbes en action.
 *
 * 1. Clique sur la zone pour poser des points : la spline passe par chacun d'eux.
 * 2. « Enregistrer l'image clé » fige la courbe à l'instant affiché.
 * 3. Déplace le curseur de temps, fais glisser les points, enregistre une 2e image clé.
 * 4. « Lecture » : la courbe passe d'une image clé à l'autre (mode linéaire ou lissé).
 */
public class CourbePrototypeApp extends Application {

    private static final double LARGEUR = 720;
    private static final double HAUTEUR = 405;
    private static final long DUREE_MS = 4000;
    private static final double RAYON_POINT = 7;
    private static final Color COULEUR = Color.web("#FF3B30");

    private final Canvas zone = new Canvas(LARGEUR, HAUTEUR);
    private final Canvas frise = new Canvas(LARGEUR, 26);
    private final Slider curseur = new Slider(0, DUREE_MS, 0);
    private final Label labelTemps = new Label();
    private final Label labelAide = new Label();
    private final Button boutonLecture = new Button("Lecture");
    private final ComboBox<ModeInterpolation> choixMode = new ComboBox<>();

    private final Annotation annotation = new Annotation(TypeAnnotation.COURBE, "#FF3B30", 4, 0, DUREE_MS);
    private final List<Point> edition = new ArrayList<>();
    private int pointDeplace = -1;
    private boolean lecture;
    private boolean majParProgramme;

    @Override
    public void start(Stage stage) {
        zone.setOnMousePressed(e -> {
            pointDeplace = pointProche(e.getX(), e.getY());
            if (pointDeplace < 0) {
                edition.add(versRelatif(e.getX(), e.getY()));
                pointDeplace = edition.size() - 1;
            }
            dessiner();
        });
        zone.setOnMouseDragged(e -> {
            if (pointDeplace >= 0) {
                edition.set(pointDeplace, versRelatif(e.getX(), e.getY()));
                dessiner();
            }
        });
        zone.setOnMouseReleased(e -> pointDeplace = -1);

        curseur.valueProperty().addListener((obs, a, b) -> {
            if (!majParProgramme) {
                suivreTemps();
            }
        });

        choixMode.getItems().addAll(ModeInterpolation.values());
        choixMode.setValue(ModeInterpolation.LISSE);
        choixMode.setOnAction(e -> suivreTemps());

        Button enregistrer = new Button("Enregistrer l'image clé");
        enregistrer.setOnAction(e -> {
            if (!edition.isEmpty()) {
                annotation.ajouterImageCle(new ImageCle(tempsCourant(), new ArrayList<>(edition)));
                dessiner();
            }
        });
        Button supprimer = new Button("Supprimer l'image clé");
        supprimer.setOnAction(e -> {
            annotation.getImagesCles().removeIf(ic -> ic.getTempsMs() == tempsCourant());
            suivreTemps();
        });
        Button effacer = new Button("Tout effacer");
        effacer.setOnAction(e -> {
            arreterLecture();
            annotation.getImagesCles().clear();
            edition.clear();
            dessiner();
        });
        boutonLecture.setOnAction(e -> {
            if (lecture) {
                arreterLecture();
            } else {
                lecture = true;
                boutonLecture.setText("Pause");
            }
        });

        HBox.setHgrow(curseur, Priority.ALWAYS);
        HBox ligneTemps = new HBox(10, boutonLecture, curseur, labelTemps);
        ligneTemps.setAlignment(Pos.CENTER_LEFT);
        HBox ligneOutils = new HBox(10, enregistrer, supprimer, effacer, new Label("Interpolation"), choixMode);
        ligneOutils.setAlignment(Pos.CENTER_LEFT);
        labelAide.setStyle("-fx-text-fill: #666666;");
        labelTemps.setMinWidth(70);

        VBox racine = new VBox(8, zone, frise, ligneTemps, ligneOutils, labelAide);
        racine.setPadding(new Insets(16));
        racine.setStyle("-fx-background-color: #fafafa;");

        stage.setTitle("Prototype : courbes et images clés");
        stage.setScene(new Scene(racine));
        stage.setResizable(false);
        stage.show();

        racine.setOpacity(0);
        FadeTransition fondu = new FadeTransition(Duration.millis(400), racine);
        fondu.setToValue(1);
        fondu.play();

        demarrerBoucleLecture();
        dessiner();
    }

    // ---------------------------------------------------------------- temps et lecture

    private long tempsCourant() {
        return Math.round(curseur.getValue() / 10.0) * 10; // pas de 10 ms
    }

    /** Quand le temps change : la courbe affichée devient la courbe interpolée à cet instant. */
    private void suivreTemps() {
        if (!annotation.getImagesCles().isEmpty()) {
            edition.clear();
            edition.addAll(Interpolateur.pointsA(annotation.getImagesCles(), tempsCourant(), choixMode.getValue()));
        }
        dessiner();
    }

    private void demarrerBoucleLecture() {
        new AnimationTimer() {
            private long precedent = -1;

            @Override
            public void handle(long maintenant) {
                if (!lecture) {
                    precedent = -1;
                    return;
                }
                if (precedent > 0) {
                    double t = curseur.getValue() + (maintenant - precedent) / 1_000_000.0;
                    majParProgramme = true;
                    curseur.setValue(t > DUREE_MS ? t - DUREE_MS : t);
                    majParProgramme = false;
                    suivreTemps();
                }
                precedent = maintenant;
            }
        }.start();
    }

    private void arreterLecture() {
        lecture = false;
        boutonLecture.setText("Lecture");
    }

    // ---------------------------------------------------------------- dessin

    private void dessiner() {
        GraphicsContext g = zone.getGraphicsContext2D();
        g.setFill(Color.web("#1c1c1e"));
        g.fillRect(0, 0, LARGEUR, HAUTEUR);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);

        // Courbes des images clés, en transparence, pour voir d'où vient et où va la courbe.
        for (ImageCle ic : annotation.getImagesCles()) {
            tracer(g, ic.getPoints(), Color.rgb(255, 255, 255, 0.18), 2);
        }

        // Courbe courante
        tracer(g, edition, COULEUR, annotation.getEpaisseur());
        for (Point p : edition) {
            double x = p.x() * LARGEUR;
            double y = p.y() * HAUTEUR;
            g.setFill(Color.WHITE);
            g.fillOval(x - RAYON_POINT, y - RAYON_POINT, 2 * RAYON_POINT, 2 * RAYON_POINT);
            g.setStroke(COULEUR);
            g.setLineWidth(2);
            g.strokeOval(x - RAYON_POINT, y - RAYON_POINT, 2 * RAYON_POINT, 2 * RAYON_POINT);
        }

        dessinerFrise();
        labelTemps.setText(String.format("%.2f s", tempsCourant() / 1000.0));
        int nb = annotation.getImagesCles().size();
        labelAide.setText(nb == 0
                ? "Clique pour poser des points, puis « Enregistrer l'image clé »."
                : nb + " image(s) clé(s). Déplace le curseur, fais glisser les points, enregistre, puis « Lecture ».");
    }

    private static void tracer(GraphicsContext g, List<Point> controle, Color couleur, double epaisseur) {
        List<Point> courbe = SplineCatmullRom.echantillonner(controle, 16);
        if (courbe.size() < 2) {
            return;
        }
        g.setStroke(couleur);
        g.setLineWidth(epaisseur);
        g.beginPath();
        g.moveTo(courbe.get(0).x() * LARGEUR, courbe.get(0).y() * HAUTEUR);
        for (int i = 1; i < courbe.size(); i++) {
            g.lineTo(courbe.get(i).x() * LARGEUR, courbe.get(i).y() * HAUTEUR);
        }
        g.stroke();
    }

    /** Frise sous la zone : un repère par image clé et la position du temps courant. */
    private void dessinerFrise() {
        GraphicsContext g = frise.getGraphicsContext2D();
        g.clearRect(0, 0, LARGEUR, frise.getHeight());
        g.setFill(Color.web("#e5e5ea"));
        g.fillRoundRect(0, 10, LARGEUR, 6, 6, 6);
        g.setFill(COULEUR);
        for (ImageCle ic : annotation.getImagesCles()) {
            double x = ic.getTempsMs() * LARGEUR / DUREE_MS;
            g.fillPolygon(new double[] {x - 6, x, x + 6, x}, new double[] {13, 4, 13, 22}, 4);
        }
        double xc = tempsCourant() * LARGEUR / DUREE_MS;
        g.setStroke(Color.web("#1c1c1e"));
        g.setLineWidth(2);
        g.strokeLine(xc, 0, xc, frise.getHeight());
    }

    // ---------------------------------------------------------------- utilitaires

    private int pointProche(double x, double y) {
        for (int i = edition.size() - 1; i >= 0; i--) {
            Point p = edition.get(i);
            if (Math.hypot(p.x() * LARGEUR - x, p.y() * HAUTEUR - y) <= RAYON_POINT + 4) {
                return i;
            }
        }
        return -1;
    }

    private static Point versRelatif(double x, double y) {
        return new Point(Math.max(0, Math.min(1, x / LARGEUR)), Math.max(0, Math.min(1, y / HAUTEUR)));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
