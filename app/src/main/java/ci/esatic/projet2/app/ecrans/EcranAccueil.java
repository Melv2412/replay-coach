package ci.esatic.projet2.app.ecrans;

import java.io.File;
import java.util.List;

import ci.esatic.projet2.app.AppContexte;
import ci.esatic.projet2.app.navigation.Ecran;
import ci.esatic.projet2.app.navigation.Navigateur;
import ci.esatic.projet2.core.modele.Projet;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

/** Écran d'accueil : la liste des modules d'entraînement. */
public final class EcranAccueil implements Ecran {

    private static final double LARGEUR_CARTE = 260;

    private final AppContexte contexte;
    private final Navigateur navigateur;
    private final BorderPane racine = new BorderPane();
    private final FlowPane cartes = new FlowPane(16, 16);

    public EcranAccueil(AppContexte contexte, Navigateur navigateur) {
        this.contexte = contexte;
        this.navigateur = navigateur;
        construire();
    }

    @Override
    public Parent vue() {
        return racine;
    }

    @Override
    public void quandAffiche() {
        recharger();
    }

    private void construire() {
        Label titre = new Label("Mes modules d'entraînement");
        titre.getStyleClass().add("titre-ecran");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Button importer = new Button("Importer…");
        importer.setOnAction(e -> importer());
        Button nouveau = new Button("Nouveau module");
        nouveau.getStyleClass().add("principal");
        nouveau.setOnAction(e -> creer());

        HBox haut = new HBox(titre, espace, importer, nouveau);
        haut.getStyleClass().add("barre-haut");
        racine.setTop(haut);

        cartes.setPadding(new Insets(24));
        ScrollPane defilement = new ScrollPane(cartes);
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        racine.setCenter(defilement);
    }

    private void recharger() {
        contexte.taches().lancer(() -> contexte.depot().listerProjets(), this::afficher);
    }

    private void afficher(List<Projet> projets) {
        cartes.getChildren().clear();
        if (projets.isEmpty()) {
            Label vide = new Label("Aucun module pour l'instant. Crée le premier avec « Nouveau module ».");
            vide.getStyleClass().add("vide");
            cartes.getChildren().add(vide);
            return;
        }
        for (int i = 0; i < projets.size(); i++) {
            VBox carte = carte(projets.get(i));
            cartes.getChildren().add(carte);
            apparaitre(carte, i);
        }
    }

    private VBox carte(Projet p) {
        Label sport = new Label(p.getSport().isBlank() ? "Sans sport" : p.getSport().toUpperCase());
        sport.getStyleClass().add("etiquette-sport");
        Label nom = new Label(p.getNom());
        nom.getStyleClass().add("carte-titre");
        nom.setWrapText(true);
        Label description = new Label(p.getDescription());
        description.getStyleClass().add("carte-info");
        description.setWrapText(true);
        description.setMaxHeight(48);
        Label modifie = new Label("Modifié " + Formats.quand(p.getModifieLe()));
        modifie.getStyleClass().add("carte-info");

        Button exporter = new Button("Exporter");
        exporter.getStyleClass().add("discret");
        exporter.setOnAction(e -> {
            e.consume();
            exporter(p);
        });
        Button supprimer = new Button("Supprimer");
        supprimer.getStyleClass().addAll("discret", "danger");
        supprimer.setOnAction(e -> {
            e.consume();
            supprimer(p);
        });
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox actions = new HBox(4, modifie, espace, exporter, supprimer);
        actions.setAlignment(Pos.CENTER_LEFT);

        Region pousse = new Region();
        VBox.setVgrow(pousse, Priority.ALWAYS);
        VBox carte = new VBox(sport, nom, description, pousse, actions);
        carte.getStyleClass().add("carte");
        carte.setPrefWidth(LARGEUR_CARTE + 120);
        carte.setMinHeight(150);
        carte.setOnMouseClicked(e -> navigateur.ouvrir(new EcranEditeur(contexte, navigateur, p.getId())));
        return carte;
    }

    /** Apparition en cascade des cartes. */
    private static void apparaitre(Region carte, int rang) {
        carte.setOpacity(0);
        Duration delai = Duration.millis(40.0 * rang);
        FadeTransition fondu = new FadeTransition(Duration.millis(260), carte);
        fondu.setToValue(1);
        TranslateTransition montee = new TranslateTransition(Duration.millis(260), carte);
        montee.setFromY(10);
        montee.setToY(0);
        ParallelTransition t = new ParallelTransition(fondu, montee);
        t.setDelay(delai);
        t.play();
    }

    // ---------------------------------------------------------------- actions

    private void creer() {
        DialogueProjet.afficher(null).ifPresent(p -> contexte.taches().lancer(
                () -> contexte.depot().enregistrerNouveau(p),
                cree -> navigateur.ouvrir(new EcranEditeur(contexte, navigateur, cree.getId()))));
    }

    private void supprimer(Projet p) {
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION,
                "Le module, ses sections et ses annotations seront supprimés. Les fichiers vidéo restent sur le disque.",
                ButtonType.OK, ButtonType.CANCEL);
        alerte.setHeaderText("Supprimer « " + p.getNom() + " » ?");
        if (alerte.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            contexte.taches().lancer(() -> contexte.depot().supprimerProjet(p.getId()), ok -> recharger());
        }
    }

    private void exporter(Projet p) {
        FileChooser choix = new FileChooser();
        choix.setTitle("Exporter le module");
        choix.setInitialFileName(p.getNom().replaceAll("[^\\p{L}\\p{N} _-]", "") + ".json");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Module (JSON)", "*.json"));
        File fichier = choix.showSaveDialog(racine.getScene().getWindow());
        if (fichier != null) {
            contexte.taches().lancer(() -> {
                Projet complet = contexte.depot().chargerComplet(p.getId()).orElseThrow();
                contexte.json().exporter(complet, fichier.toPath());
                return fichier;
            }, f -> new Alert(Alert.AlertType.INFORMATION, "Module exporté dans " + f.getName()).show());
        }
    }

    private void importer() {
        FileChooser choix = new FileChooser();
        choix.setTitle("Importer un module");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Module (JSON)", "*.json"));
        File fichier = choix.showOpenDialog(racine.getScene().getWindow());
        if (fichier != null) {
            contexte.taches().lancer(() -> contexte.json().importer(fichier.toPath(), contexte.depot()),
                    p -> recharger());
        }
    }
}
