package ci.esatic.projet2.app.prototype;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Application;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * PROTOTYPE A (étape 2) : zoom vidéo synchronisé.
 *
 * Question à valider : peut-on brancher UN SEUL MediaPlayer sur PLUSIEURS MediaView,
 * dont une recadrée avec setViewport() ? Si oui, les fenêtres de zoom sont
 * synchronisées par construction (même lecteur = même instant).
 *
 * Utilisation :
 *  1. « Ouvrir une vidéo » (MP4 H.264).
 *  2. Tracer un rectangle à la souris sur la vidéo : une fenêtre de zoom s'ouvre.
 *  3. Tester lecture, pause, déplacement dans le temps, vitesses, plusieurs zooms.
 */
public class ZoomPrototypeApp extends Application {

    private static final double LARGEUR_VUE = 720;
    private static final double LARGEUR_ZOOM = 420;

    private final MediaView vuePrincipale = new MediaView();
    private final Pane calqueSelection = new Pane();
    private final Rectangle selection = new Rectangle();
    private final Slider barreTemps = new Slider();
    private final Label labelTemps = new Label("00:00.000 / 00:00.000");
    private final Label labelInfo = new Label("Ouvre une vidéo MP4 pour commencer.");
    private final Button boutonLecture = new Button("Lecture");
    private final List<Stage> fenetresZoom = new ArrayList<>();

    private MediaPlayer lecteur;
    private double debutX;
    private double debutY;
    private boolean deplacementBarre;

    @Override
    public void start(Stage stage) {
        vuePrincipale.setFitWidth(LARGEUR_VUE);
        vuePrincipale.setFitHeight(480);
        vuePrincipale.setPreserveRatio(true);

        selection.setFill(Color.TRANSPARENT);
        selection.setStroke(Color.web("#ff3b30"));
        selection.setStrokeWidth(2);
        selection.setVisible(false);
        calqueSelection.getChildren().add(selection);
        calqueSelection.setPickOnBounds(true);
        brancherSelectionSouris();

        StackPane zoneVideo = new StackPane(vuePrincipale, calqueSelection);
        zoneVideo.setAlignment(Pos.TOP_LEFT);
        zoneVideo.setStyle("-fx-background-color: #111111;");
        zoneVideo.setMinSize(LARGEUR_VUE, LARGEUR_VUE * 9 / 16);
        zoneVideo.setMaxSize(LARGEUR_VUE, Region.USE_PREF_SIZE);

        Button boutonOuvrir = new Button("Ouvrir une vidéo");
        boutonOuvrir.setOnAction(e -> ouvrirVideo(stage));

        boutonLecture.setDisable(true);
        boutonLecture.setOnAction(e -> basculerLecture());

        ComboBox<Double> vitesse = new ComboBox<>();
        vitesse.getItems().addAll(0.25, 0.5, 1.0, 2.0);
        vitesse.setValue(1.0);
        vitesse.setOnAction(e -> {
            if (lecteur != null) {
                lecteur.setRate(vitesse.getValue());
            }
        });

        barreTemps.setDisable(true);
        HBox.setHgrow(barreTemps, Priority.ALWAYS);
        barreTemps.setOnMousePressed(e -> deplacementBarre = true);
        barreTemps.setOnMouseReleased(e -> {
            deplacementBarre = false;
            if (lecteur != null) {
                lecteur.seek(Duration.seconds(barreTemps.getValue()));
            }
        });

        HBox controles = new HBox(10, boutonOuvrir, boutonLecture, new Label("Vitesse"), vitesse,
                barreTemps, labelTemps);
        controles.setAlignment(Pos.CENTER_LEFT);
        controles.setPadding(new Insets(10, 0, 0, 0));

        labelInfo.setStyle("-fx-text-fill: #555555;");

        BorderPane racine = new BorderPane();
        racine.setCenter(zoneVideo);
        racine.setBottom(new VBox(6, controles, labelInfo));
        racine.setPadding(new Insets(16));

        stage.setTitle("Prototype A : zoom vidéo synchronisé");
        stage.setScene(new Scene(racine));
        stage.setOnCloseRequest(e -> fermerTout());
        stage.show();
    }

    // ---------------------------------------------------------------- vidéo

    private void ouvrirVideo(Stage stage) {
        FileChooser choix = new FileChooser();
        choix.setTitle("Choisir une vidéo MP4");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Vidéo MP4", "*.mp4", "*.m4v"));
        File fichier = choix.showOpenDialog(stage);
        if (fichier == null) {
            return;
        }
        fermerZooms();
        if (lecteur != null) {
            lecteur.dispose();
        }

        Media media = new Media(fichier.toURI().toString());
        lecteur = new MediaPlayer(media);
        vuePrincipale.setMediaPlayer(lecteur);

        lecteur.setOnError(() -> labelInfo.setText("Erreur de lecture : " + lecteur.getError().getMessage()
                + " (format non supporté ? convertir en MP4 H.264 + AAC)"));

        lecteur.setOnReady(() -> {
            Duration total = media.getDuration();
            barreTemps.setMax(total.toSeconds());
            barreTemps.setDisable(false);
            boutonLecture.setDisable(false);
            labelInfo.setText("Vidéo " + media.getWidth() + " x " + media.getHeight()
                    + " px. Trace un rectangle sur la vidéo pour ouvrir un zoom.");
        });

        lecteur.currentTimeProperty().addListener((obs, ancien, actuel) -> {
            if (!deplacementBarre) {
                barreTemps.setValue(actuel.toSeconds());
            }
            labelTemps.setText(formater(actuel) + " / " + formater(media.getDuration()));
        });

        lecteur.setOnEndOfMedia(() -> {
            lecteur.pause();
            boutonLecture.setText("Lecture");
        });
    }

    private void basculerLecture() {
        if (lecteur == null) {
            return;
        }
        if (lecteur.getStatus() == MediaPlayer.Status.PLAYING) {
            lecteur.pause();
            boutonLecture.setText("Lecture");
        } else {
            lecteur.play();
            boutonLecture.setText("Pause");
        }
    }

    // ---------------------------------------------------------------- sélection et zoom

    private void brancherSelectionSouris() {
        calqueSelection.setOnMousePressed(e -> {
            if (lecteur == null) {
                return;
            }
            debutX = e.getX();
            debutY = e.getY();
            selection.setX(debutX);
            selection.setY(debutY);
            selection.setWidth(0);
            selection.setHeight(0);
            selection.setVisible(true);
        });
        calqueSelection.setOnMouseDragged(e -> {
            if (lecteur == null) {
                return;
            }
            selection.setX(Math.min(debutX, e.getX()));
            selection.setY(Math.min(debutY, e.getY()));
            selection.setWidth(Math.abs(e.getX() - debutX));
            selection.setHeight(Math.abs(e.getY() - debutY));
        });
        calqueSelection.setOnMouseReleased(e -> {
            if (lecteur == null) {
                return;
            }
            selection.setVisible(false);
            if (selection.getWidth() > 10 && selection.getHeight() > 10) {
                ouvrirZoom(selection.getX(), selection.getY(), selection.getWidth(), selection.getHeight());
            }
        });
    }

    /**
     * Convertit la zone choisie (en pixels de la vue) en pixels de la vidéo,
     * puis ouvre une fenêtre dont la MediaView partage le même MediaPlayer.
     */
    private void ouvrirZoom(double x, double y, double largeur, double hauteur) {
        Media media = lecteur.getMedia();
        if (media.getWidth() <= 0) {
            return;
        }
        double echelle = vuePrincipale.getLayoutBounds().getWidth() / media.getWidth();
        Rectangle2D zoneVideo = new Rectangle2D(
                clamp(x / echelle, 0, media.getWidth()),
                clamp(y / echelle, 0, media.getHeight()),
                Math.min(largeur / echelle, media.getWidth()),
                Math.min(hauteur / echelle, media.getHeight()));

        MediaView vueZoom = new MediaView(lecteur); // ← le même lecteur
        vueZoom.setViewport(zoneVideo);
        vueZoom.setPreserveRatio(true);
        vueZoom.setFitWidth(LARGEUR_ZOOM);

        Label infoZoom = new Label();
        ChangeListener<Duration> suivi = (obs, a, t) -> infoZoom.setText("t = " + formater(t));
        lecteur.currentTimeProperty().addListener(suivi);

        StackPane racine = new StackPane(vueZoom, infoZoom);
        StackPane.setAlignment(infoZoom, Pos.BOTTOM_LEFT);
        infoZoom.setStyle("-fx-text-fill: white; -fx-background-color: rgba(0,0,0,0.55); -fx-padding: 3 6;");
        racine.setStyle("-fx-background-color: #000000;");

        Stage fenetre = new Stage();
        fenetre.setTitle("Zoom " + (fenetresZoom.size() + 1));
        fenetre.setScene(new Scene(racine));
        fenetre.setOnHidden(e -> {
            lecteur.currentTimeProperty().removeListener(suivi);
            fenetresZoom.remove(fenetre);
        });
        fenetresZoom.add(fenetre);
        fenetre.show();
    }

    private void fermerZooms() {
        new ArrayList<>(fenetresZoom).forEach(Stage::close);
    }

    private void fermerTout() {
        fermerZooms();
        if (lecteur != null) {
            lecteur.dispose();
        }
    }

    // ---------------------------------------------------------------- utilitaires

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static String formater(Duration d) {
        if (d == null || d.isUnknown()) {
            return "--:--.---";
        }
        long ms = (long) d.toMillis();
        return String.format("%02d:%02d.%03d", ms / 60000, (ms / 1000) % 60, ms % 1000);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
