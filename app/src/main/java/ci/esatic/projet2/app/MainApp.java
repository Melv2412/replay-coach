package ci.esatic.projet2.app;

import ci.esatic.projet2.core.ProjetInfo;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Fenêtre de démarrage (étape 1 : socle).
 * Elle sera remplacée par l'écran d'accueil à l'étape 4.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Label titre = new Label("Entraînement sportif");
        titre.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #1d1d1f;");

        Label sousTitre = new Label("Socle du projet prêt : core, persistence, iot-client, app, iot-service.");
        sousTitre.setStyle("-fx-font-size: 14px; -fx-text-fill: #555555;");

        Label version = new Label("Java " + System.getProperty("java.version")
                + "  ·  JavaFX " + System.getProperty("javafx.runtime.version"));
        version.setStyle("-fx-font-size: 12px; -fx-text-fill: #888888;");

        VBox racine = new VBox(10, titre, sousTitre, version);
        racine.setAlignment(Pos.CENTER_LEFT);
        racine.setPadding(new Insets(40));
        racine.setStyle("-fx-background-color: #fafafa;");

        stage.setTitle(ProjetInfo.titreFenetre());
        stage.setScene(new Scene(racine, 720, 420));
        stage.show();

        animerEntree(racine);
    }

    /** Apparition en fondu avec une légère montée. */
    private void animerEntree(VBox racine) {
        racine.setOpacity(0);
        FadeTransition fondu = new FadeTransition(Duration.millis(450), racine);
        fondu.setToValue(1);
        TranslateTransition montee = new TranslateTransition(Duration.millis(450), racine);
        montee.setFromY(12);
        montee.setToY(0);
        new ParallelTransition(fondu, montee).play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
