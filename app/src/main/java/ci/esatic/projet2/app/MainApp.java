package ci.esatic.projet2.app;

import ci.esatic.projet2.app.ecrans.EcranAccueil;
import ci.esatic.projet2.app.navigation.Navigateur;
import ci.esatic.projet2.core.ProjetInfo;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Application principale : écran d'accueil, puis éditeur, lecteur annoté et mode apprenant.
 * Les données sont dans ~/.projet2/projet2.db.
 */
public class MainApp extends Application {

    private AppContexte contexte;

    @Override
    public void start(Stage stage) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> AppContexte.afficherErreur(e));
        contexte = new AppContexte();
        Navigateur navigateur = new Navigateur();
        navigateur.demarrer(new EcranAccueil(contexte, navigateur));

        Scene scene = new Scene(navigateur.racine(), 1240, 800);
        scene.getStylesheets().add(MainApp.class.getResource("style.css").toExternalForm());
        stage.setTitle(ProjetInfo.titreFenetre());
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            if (!navigateur.peutQuitter()) {
                e.consume();
            }
        });
        stage.show();

        navigateur.racine().setOpacity(0);
        FadeTransition fondu = new FadeTransition(Duration.millis(450), navigateur.racine());
        fondu.setToValue(1);
        fondu.play();
    }

    @Override
    public void stop() {
        if (contexte != null) {
            contexte.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
