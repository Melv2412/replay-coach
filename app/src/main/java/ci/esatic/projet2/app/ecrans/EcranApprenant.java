package ci.esatic.projet2.app.ecrans;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.app.AppContexte;
import ci.esatic.projet2.app.capteur.GraphiqueCapteur;
import ci.esatic.projet2.app.lecteur.AnnotateurImageVue;
import ci.esatic.projet2.app.lecteur.LecteurAnnoteVue;
import ci.esatic.projet2.app.navigation.Ecran;
import ci.esatic.projet2.app.navigation.Navigateur;
import ci.esatic.projet2.core.modele.LienCapteur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.media.MediaPlayer;
import javafx.scene.web.WebView;
import javafx.util.Duration;

/**
 * Mode apprenant : lecture du module, sans outils d'édition.
 * Chapitres à gauche ; à droite, le texte puis les médias (vidéos avec leurs annotations).
 */
public final class EcranApprenant implements Ecran {

    private static final double LARGEUR_CONTENU = 820;

    private final AppContexte contexte;
    private final Navigateur navigateur;
    private final long projetId;
    private final BorderPane racine = new BorderPane();
    private final Label titre = new Label();
    private final VBox chapitres = new VBox(4);
    private final VBox contenu = new VBox(16);
    private final List<LecteurAnnoteVue> lecteursVideo = new ArrayList<>();
    private final List<MediaPlayer> lecteursSon = new ArrayList<>();
    private Projet projet;

    public EcranApprenant(AppContexte contexte, Navigateur navigateur, long projetId) {
        this.contexte = contexte;
        this.navigateur = navigateur;
        this.projetId = projetId;
        construire();
    }

    @Override
    public Parent vue() {
        return racine;
    }

    @Override
    public void quandAffiche() {
        contexte.taches().lancer(() -> contexte.depot().chargerComplet(projetId).orElseThrow(), p -> {
            projet = p;
            titre.setText(p.getNom());
            construireChapitres();
            afficherChapitre(p.getSections().isEmpty() ? -1 : 0);
        });
    }

    @Override
    public void fermer() {
        libererMedias();
    }

    private void construire() {
        Button retour = new Button("← Éditeur");
        retour.getStyleClass().add("discret");
        retour.setOnAction(e -> navigateur.retour());
        titre.getStyleClass().add("titre-ecran");
        Label mode = new Label("Mode apprenant");
        mode.getStyleClass().add("sous-titre");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox haut = new HBox(retour, titre, espace, mode);
        haut.getStyleClass().add("barre-haut");
        racine.setTop(haut);

        Label titreChapitres = new Label("Chapitres");
        titreChapitres.getStyleClass().add("titre-bloc");
        VBox gauche = new VBox(10, titreChapitres, chapitres);
        gauche.getStyleClass().add("panneau");
        gauche.setPrefWidth(240);
        BorderPane.setMargin(gauche, new Insets(16, 8, 20, 20));
        racine.setLeft(gauche);

        contenu.setPadding(new Insets(16, 20, 40, 12));
        contenu.setMaxWidth(LARGEUR_CONTENU + 40);
        ScrollPane defilement = new ScrollPane(contenu);
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        racine.setCenter(defilement);
    }

    private void construireChapitres() {
        chapitres.getChildren().clear();
        List<Section> sections = projet.getSections();
        for (int i = 0; i < sections.size(); i++) {
            int rang = i;
            Label numero = new Label(String.valueOf(i + 1));
            numero.getStyleClass().add("chapitre-numero");
            numero.setMinWidth(18);
            Label nom = new Label(sections.get(i).getTitre());
            nom.setWrapText(true);
            HBox ligne = new HBox(8, numero, nom);
            ligne.setAlignment(Pos.CENTER_LEFT);
            ligne.getStyleClass().add("chapitre");
            ligne.setOnMouseClicked(e -> afficherChapitre(rang));
            chapitres.getChildren().add(ligne);
        }
    }

    private void afficherChapitre(int rang) {
        libererMedias();
        contenu.getChildren().clear();
        for (int i = 0; i < chapitres.getChildren().size(); i++) {
            Node n = chapitres.getChildren().get(i);
            n.getStyleClass().remove("actif");
            if (i == rang) {
                n.getStyleClass().add("actif");
            }
        }
        if (rang < 0) {
            Label vide = new Label("Ce module ne contient encore aucune section.");
            vide.getStyleClass().add("vide");
            contenu.getChildren().add(vide);
            return;
        }

        Section s = projet.getSections().get(rang);
        Label titreSection = new Label(s.getTitre());
        titreSection.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        contenu.getChildren().add(titreSection);
        if (!s.getContenuHtml().isBlank()) {
            contenu.getChildren().add(texte(s.getContenuHtml()));
        }
        for (Media m : s.getMedias()) {
            contenu.getChildren().add(media(m));
        }
        contenu.getChildren().add(navigationBas(rang));

        contenu.setOpacity(0);
        FadeTransition fondu = new FadeTransition(Duration.millis(280), contenu);
        fondu.setToValue(1);
        TranslateTransition glisse = new TranslateTransition(Duration.millis(280), contenu);
        glisse.setFromY(12);
        glisse.setToY(0);
        fondu.play();
        glisse.play();
    }

    /** Texte HTML ; la hauteur s'adapte au contenu une fois la page chargée. */
    private Node texte(String html) {
        WebView web = new WebView();
        web.setPrefWidth(LARGEUR_CONTENU);
        web.setPrefHeight(120);
        web.setContextMenuEnabled(false);
        web.getEngine().getLoadWorker().stateProperty().addListener((obs, a, etat) -> {
            if (etat == Worker.State.SUCCEEDED) {
                Object h = web.getEngine().executeScript("document.body.scrollHeight");
                if (h instanceof Number n) {
                    web.setPrefHeight(n.doubleValue() + 24);
                }
            }
        });
        web.getEngine().loadContent(html);
        return web;
    }

    private Node media(Media m) {
        File f = new File(m.getChemin());
        if (!f.exists()) {
            Label manquant = new Label("Fichier introuvable : " + f.getName());
            manquant.getStyleClass().add("introuvable");
            return manquant;
        }
        return switch (m.getType()) {
            case IMAGE -> {
                if (m.getAnnotations().isEmpty()) {
                    ImageView iv = new ImageView(new Image(f.toURI().toString(), LARGEUR_CONTENU, 0, true, true, true));
                    iv.setPreserveRatio(true);
                    yield iv;
                }
                AnnotateurImageVue imageAnnotee = new AnnotateurImageVue();
                imageAnnotee.setEditionActive(false);
                imageAnnotee.charger(f, m.getAnnotations());
                yield imageAnnotee;
            }
            case VIDEO -> {
                LecteurAnnoteVue lecteur = new LecteurAnnoteVue();
                lecteur.setEditionActive(false);
                lecteur.charger(f, m.getAnnotations());
                lecteur.chargerMarqueurs(m.getMarqueurs());
                lecteursVideo.add(lecteur);
                ajouterCourbesCapteur(m, lecteur);
                yield lecteur;
            }
            case AUDIO -> son(f);
        };
    }

    /** Si la vidéo est liée à une session et que le service IoT répond : courbes sous la vidéo. */
    private void ajouterCourbesCapteur(Media m, LecteurAnnoteVue lecteur) {
        record Courbes(LienCapteur lien, ci.esatic.projet2.iotclient.IotTypes.DonneesSession donnees) {
        }
        contexte.taches().lancer(() -> {
            var lien = contexte.depot().liensCapteur().trouver(m.getId());
            if (lien.isEmpty() || contexte.iot().sante().isEmpty()) {
                return null;
            }
            return new Courbes(lien.get(), contexte.iot().donnees(lien.get().sessionId()));
        }, courbes -> {
            if (courbes != null && lecteursVideo.contains(lecteur)) {
                GraphiqueCapteur graphique = new GraphiqueCapteur();
                graphique.afficherSession(courbes.donnees(), courbes.lien().decalageMs());
                lecteur.setEcouteurTemps(graphique::setTempsVideo);
                lecteur.ajouterSousLaVideo(graphique);
            }
        }, erreur -> { }); // service indisponible : on affiche la vidéo sans courbes
    }

    private Node son(File f) {
        MediaPlayer lecteur = new MediaPlayer(new javafx.scene.media.Media(f.toURI().toString()));
        lecteursSon.add(lecteur);
        Button bouton = new Button("▶  Écouter");
        bouton.setOnAction(e -> {
            if (lecteur.getStatus() == MediaPlayer.Status.PLAYING) {
                lecteur.pause();
                bouton.setText("▶  Écouter");
            } else {
                lecteur.play();
                bouton.setText("❚❚  Pause");
            }
        });
        lecteur.setOnEndOfMedia(() -> {
            lecteur.stop();
            bouton.setText("▶  Écouter");
        });
        Label nom = new Label(f.getName());
        nom.getStyleClass().add("sous-titre");
        HBox ligne = new HBox(10, bouton, nom);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    private Node navigationBas(int rang) {
        Button precedent = new Button("← Chapitre précédent");
        precedent.setDisable(rang <= 0);
        precedent.setOnAction(e -> afficherChapitre(rang - 1));
        Button suivant = new Button("Chapitre suivant →");
        suivant.getStyleClass().add("principal");
        suivant.setDisable(rang >= projet.getSections().size() - 1);
        suivant.setOnAction(e -> afficherChapitre(rang + 1));
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox ligne = new HBox(precedent, espace, suivant);
        ligne.setPadding(new Insets(16, 0, 0, 0));
        return ligne;
    }

    private void libererMedias() {
        lecteursVideo.forEach(LecteurAnnoteVue::fermer);
        lecteursVideo.clear();
        lecteursSon.forEach(MediaPlayer::dispose);
        lecteursSon.clear();
    }
}
