package ci.esatic.projet2.app;

import java.nio.file.Path;

import ci.esatic.projet2.app.ecrans.EcranAccueil;
import ci.esatic.projet2.app.navigation.Navigateur;
import ci.esatic.projet2.core.ProjetInfo;
import ci.esatic.projet2.persistence.BaseDeDonnees;
import ci.esatic.projet2.persistence.PersistenceException;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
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
        contexte = ouvrirContexte();
        if (contexte == null) {
            Platform.exit();
            return;
        }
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

    /**
     * Ouvre la base. Si elle est abîmée, propose de la mettre de côté (renommée, jamais supprimée)
     * et de repartir d'une base vide, au lieu de planter au démarrage.
     */
    private static AppContexte ouvrirContexte() {
        try {
            return new AppContexte();
        } catch (PersistenceException e) {
            Alert question = new Alert(Alert.AlertType.CONFIRMATION,
                    e.getMessage() + "\n\nMettre ce fichier de côté et repartir d'une base vide ?\n"
                            + "Le fichier n'est pas supprimé : il est renommé dans le même dossier.",
                    ButtonType.YES, ButtonType.NO);
            question.setHeaderText("Base de données illisible");
            if (question.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
                return null;
            }
            Path ancien = BaseDeDonnees.mettreDeCote(AppContexte.FICHIER_BASE);
            AppContexte contexte = new AppContexte();
            new Alert(Alert.AlertType.INFORMATION, "Ancienne base conservée sous :\n" + ancien).show();
            return contexte;
        }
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
