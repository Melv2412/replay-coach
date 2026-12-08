package ci.esatic.projet2.app.ecrans;

import java.io.File;
import java.util.List;

import ci.esatic.projet2.app.AppContexte;
import ci.esatic.projet2.app.capteur.PanneauCapteur;
import ci.esatic.projet2.app.lecteur.AnnotateurImageVue;
import ci.esatic.projet2.app.lecteur.EditeurAnnotations;
import ci.esatic.projet2.app.lecteur.LecteurAnnoteVue;
import ci.esatic.projet2.app.lecteur.SauvegardeAnnotations;
import ci.esatic.projet2.app.navigation.Ecran;
import ci.esatic.projet2.app.navigation.Navigateur;
import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.TypeMedia;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/** Annotation d'un média du module : vidéo (lecteur de l'étape 8) ou image fixe. */
public final class EcranLecteur implements Ecran {

    /** Ce qu'on charge depuis la base pour ce média. */
    private record Contenu(List<Annotation> annotations, List<Marqueur> marqueurs) {
    }

    private final AppContexte contexte;
    private final Navigateur navigateur;
    private final Media media;
    private final BorderPane racine = new BorderPane();
    private final EditeurAnnotations lecteur;
    private final Label etat = new Label();
    private PanneauCapteur panneauCapteur;

    public EcranLecteur(AppContexte contexte, Navigateur navigateur, Media media) {
        this.contexte = contexte;
        this.navigateur = navigateur;
        this.media = media;
        this.lecteur = media.getType() == TypeMedia.IMAGE ? new AnnotateurImageVue() : new LecteurAnnoteVue();
        construire();
        contexte.taches().lancer(
                () -> new Contenu(contexte.depot().annotations().listerParMedia(media.getId()),
                        contexte.depot().marqueurs().listerParMedia(media.getId())),
                contenu -> {
                    lecteur.charger(new File(media.getChemin()), contenu.annotations());
                    lecteur.chargerMarqueurs(contenu.marqueurs());
                });
        // Panneau capteur : seulement pour une vidéo, et seulement si le service IoT répond.
        if (lecteur instanceof LecteurAnnoteVue video) {
            contexte.taches().lancer(() -> contexte.iot().sante().isPresent(), present -> {
                if (present && racine.getScene() != null) {
                    panneauCapteur = new PanneauCapteur(contexte.iot(), contexte, media, video);
                    video.ajouterSousLaVideo(panneauCapteur);
                }
            });
        }
    }

    @Override
    public Parent vue() {
        return racine;
    }

    private void construire() {
        Button retour = new Button("← Éditeur");
        retour.getStyleClass().add("discret");
        retour.setOnAction(e -> navigateur.retour());
        Label titre = new Label(new File(media.getChemin()).getName());
        titre.getStyleClass().add("titre-ecran");
        etat.getStyleClass().add("enregistre");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Button enregistrer = new Button("Enregistrer");
        enregistrer.getStyleClass().add("principal");
        enregistrer.disableProperty().bind(lecteur.modifieProperty().not());
        enregistrer.setOnAction(e -> enregistrer(false));
        lecteur.modifieProperty().addListener((obs, a, modifie) -> etat.setText(modifie ? "Modifications non enregistrées" : "Enregistré"));

        HBox haut = new HBox(retour, titre, espace, etat, enregistrer);
        haut.getStyleClass().add("barre-haut");
        racine.setTop(haut);
        ScrollPane defilement = new ScrollPane(lecteur.vue());
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        racine.setCenter(defilement);
    }

    /** @param synchrone vrai pour attendre la fin (avant de quitter l'écran) */
    private boolean enregistrer(boolean synchrone) {
        List<Annotation> annotations = lecteur.getAnnotations();
        List<Annotation> supprimees = lecteur.getAnnotationsSupprimees();
        List<Marqueur> marqueurs = lecteur.getMarqueurs();
        List<Marqueur> marqueursSupprimes = lecteur.getMarqueursSupprimes();
        Long duree = lecteur.dureeConnueMs().orElse(null);
        Runnable travail = () -> {
            SauvegardeAnnotations.enregistrer(contexte.base(), contexte.depot(), media, annotations, supprimees,
                    marqueurs, marqueursSupprimes, duree);
            contexte.depot().projets().toucherParMedia(media.getId());
        };
        if (synchrone) {
            try {
                travail.run();
                lecteur.marquerEnregistre();
                return true;
            } catch (RuntimeException e) {
                AppContexte.afficherErreur(e);
                return false;
            }
        }
        contexte.taches().lancer(() -> {
            travail.run();
            return true;
        }, ok -> lecteur.marquerEnregistre());
        return true;
    }

    @Override
    public boolean peutQuitter() {
        if (!lecteur.modifieProperty().get()) {
            return true;
        }
        ButtonType oui = new ButtonType("Enregistrer");
        ButtonType non = new ButtonType("Ne pas enregistrer");
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, "Les annotations ou les marqueurs de ce média ont été modifiés.",
                oui, non, ButtonType.CANCEL);
        alerte.setHeaderText("Enregistrer les modifications ?");
        ButtonType choix = alerte.showAndWait().orElse(ButtonType.CANCEL);
        if (choix == oui) {
            return enregistrer(true);
        }
        return choix == non;
    }

    @Override
    public void fermer() {
        if (panneauCapteur != null) {
            panneauCapteur.fermer();
        }
        lecteur.fermer();
    }
}
