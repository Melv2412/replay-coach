package ci.esatic.projet2.app.lecteur;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.core.modele.TypeMedia;
import ci.esatic.projet2.persistence.BaseDeDonnees;
import ci.esatic.projet2.persistence.PersistenceException;
import ci.esatic.projet2.persistence.ProjetDepot;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Démonstration de l'étape 8 : ouvrir une vidéo, l'annoter, enregistrer dans la base SQLite.
 *
 * La base est dans le dossier personnel : ~/.projet2/projet2.db.
 * Une vidéo ouverte pour la première fois devient un nouveau projet (1 section, 1 média) ;
 * en la rouvrant, on retrouve ses annotations.
 */
public class LecteurAnnoteApp extends Application {

    private BaseDeDonnees base;
    private ProjetDepot depot;
    private final LecteurAnnoteVue lecteur = new LecteurAnnoteVue();
    private final Label labelFichier = new Label("Aucune vidéo");
    private Media mediaCourant;

    @Override
    public void start(Stage stage) {
        Path fichierBase = Path.of(System.getProperty("user.home"), ".projet2", "projet2.db");
        base = BaseDeDonnees.ouvrir(fichierBase);
        depot = new ProjetDepot(base);

        Button ouvrir = new Button("Ouvrir une vidéo");
        ouvrir.setOnAction(e -> ouvrirVideo(stage));
        Button enregistrer = new Button("Enregistrer");
        enregistrer.disableProperty().bind(lecteur.modifieProperty().not());
        enregistrer.setOnAction(e -> enregistrer());
        lecteur.modifieProperty().addListener((obs, a, b) -> majTitre(stage));

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label infoBase = new Label("Base : " + fichierBase);
        infoBase.setStyle("-fx-text-fill: #888888;");
        HBox haut = new HBox(10, ouvrir, enregistrer, labelFichier, espace, infoBase);
        haut.setAlignment(Pos.CENTER_LEFT);
        haut.setPadding(new Insets(12, 12, 0, 12));

        BorderPane racine = new BorderPane(lecteur);
        racine.setTop(haut);
        racine.setStyle("-fx-background-color: #fafafa;");

        stage.setScene(new Scene(racine));
        majTitre(stage);
        stage.setOnCloseRequest(e -> {
            if (!confirmerPerteModifications()) {
                e.consume();
            }
        });
        stage.show();

        racine.setOpacity(0);
        FadeTransition fondu = new FadeTransition(Duration.millis(400), racine);
        fondu.setToValue(1);
        fondu.play();
    }

    private void ouvrirVideo(Stage stage) {
        if (!confirmerPerteModifications()) {
            return;
        }
        FileChooser choix = new FileChooser();
        choix.setTitle("Choisir une vidéo MP4");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Vidéo MP4", "*.mp4", "*.m4v"));
        File fichier = choix.showOpenDialog(stage);
        if (fichier == null) {
            return;
        }
        try {
            String chemin = fichier.getAbsolutePath();
            mediaCourant = depot.medias().trouverParChemin(chemin).orElseGet(() -> creerProjetPour(fichier));
            List<Annotation> existantes = depot.annotations().listerParMedia(mediaCourant.getId());
            lecteur.charger(fichier, existantes);
            labelFichier.setText(fichier.getName() + "  ·  " + existantes.size() + " annotation(s) chargée(s)");
            majTitre(stage);
        } catch (PersistenceException ex) {
            erreur("Impossible d'ouvrir la vidéo dans la base", ex);
        }
    }

    /** Première ouverture d'une vidéo : on crée un projet qui la contient. */
    private Media creerProjetPour(File fichier) {
        Projet projet = new Projet(fichier.getName(), "", "Créé depuis le lecteur annoté");
        Section section = new Section("Vidéo", "");
        Media media = new Media(TypeMedia.VIDEO, fichier.getAbsolutePath());
        section.ajouterMedia(media);
        projet.ajouterSection(section);
        depot.enregistrerNouveau(projet);
        return media;
    }

    private void enregistrer() {
        if (mediaCourant == null) {
            return;
        }
        try {
            Long duree = lecteur.getDuree().filter(d -> !d.isUnknown()).map(d -> (long) d.toMillis()).orElse(null);
            SauvegardeAnnotations.enregistrer(base, depot, mediaCourant,
                    lecteur.getAnnotations(), lecteur.getAnnotationsSupprimees(), duree);
            lecteur.marquerEnregistre();
        } catch (PersistenceException ex) {
            erreur("L'enregistrement a échoué : rien n'a été modifié dans la base", ex);
        }
    }

    /** Vrai si on peut continuer (rien à perdre, ou l'utilisateur a choisi). */
    private boolean confirmerPerteModifications() {
        if (!lecteur.modifieProperty().get()) {
            return true;
        }
        ButtonType enregistrer = new ButtonType("Enregistrer");
        ButtonType abandonner = new ButtonType("Ne pas enregistrer");
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, "Les annotations ont été modifiées.",
                enregistrer, abandonner, ButtonType.CANCEL);
        alerte.setHeaderText("Enregistrer les modifications ?");
        ButtonType choix = alerte.showAndWait().orElse(ButtonType.CANCEL);
        if (choix == enregistrer) {
            enregistrer();
            return !lecteur.modifieProperty().get();
        }
        return choix == abandonner;
    }

    private void majTitre(Stage stage) {
        String nom = mediaCourant == null ? "" : " - " + new File(mediaCourant.getChemin()).getName();
        stage.setTitle("Lecteur annoté" + nom + (lecteur.modifieProperty().get() ? " *" : ""));
    }

    private static void erreur(String message, Exception ex) {
        Alert a = new Alert(Alert.AlertType.ERROR, ex.getMessage());
        a.setHeaderText(message);
        a.showAndWait();
    }

    @Override
    public void stop() {
        lecteur.fermer();
        if (base != null) {
            base.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
