package ci.esatic.projet2.app.ecrans;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.app.AppContexte;
import ci.esatic.projet2.app.navigation.Ecran;
import ci.esatic.projet2.app.navigation.Navigateur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.core.modele.TypeMedia;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.HTMLEditor;
import javafx.stage.FileChooser;
import javafx.util.Duration;

/**
 * Éditeur d'un module : sections à gauche, contenu de la section au centre.
 * Toutes les modifications sont enregistrées automatiquement dans la base.
 */
public final class EcranEditeur implements Ecran {

    private static final double LARGEUR_VIGNETTE = 160;
    private static final double HAUTEUR_VIGNETTE = 90;

    private final AppContexte contexte;
    private final Navigateur navigateur;
    private final long projetId;

    private final BorderPane racine = new BorderPane();
    private final Label titreProjet = new Label();
    private final Label etatEnregistrement = new Label();
    private final ObservableList<Section> sections = FXCollections.observableArrayList();
    private final ListView<Section> listeSections = new ListView<>(sections);
    private final StackPane zoneContenu = new StackPane();

    private final TextField champTitre = new TextField();
    private final HTMLEditor editeurTexte = new HTMLEditor();
    private final FlowPane tuiles = new FlowPane(12, 12);
    private final PauseTransition attenteTexte = new PauseTransition(Duration.millis(900));

    private Projet projet;
    private Section courante;
    private boolean texteModifie;
    private Node contenuSection;

    public EcranEditeur(AppContexte contexte, Navigateur navigateur, long projetId) {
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
        recharger();
    }

    @Override
    public boolean peutQuitter() {
        enregistrerTexteMaintenant();
        return true;
    }

    // ================================================================ construction

    private void construire() {
        Button retour = new Button("← Modules");
        retour.getStyleClass().add("discret");
        retour.setOnAction(e -> navigateur.retour());
        titreProjet.getStyleClass().add("titre-ecran");
        Button renommer = new Button("Modifier…");
        renommer.getStyleClass().add("discret");
        renommer.setOnAction(e -> modifierProjet());
        etatEnregistrement.getStyleClass().add("enregistre");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Button apprenant = new Button("Mode apprenant");
        apprenant.getStyleClass().add("principal");
        apprenant.setOnAction(e -> {
            enregistrerTexteMaintenant();
            navigateur.ouvrir(new EcranApprenant(contexte, navigateur, projetId));
        });
        HBox haut = new HBox(retour, titreProjet, renommer, espace, etatEnregistrement, apprenant);
        haut.getStyleClass().add("barre-haut");
        racine.setTop(haut);

        racine.setLeft(construirePanneauSections());
        construireContenuSection();
        zoneContenu.setPadding(new Insets(16, 20, 20, 8));
        racine.setCenter(zoneContenu);
        afficherAucuneSection();
    }

    private Node construirePanneauSections() {
        Label titre = new Label("Sections");
        titre.getStyleClass().add("titre-bloc");

        listeSections.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Section s, boolean vide) {
                super.updateItem(s, vide);
                setText(vide || s == null ? null : (getIndex() + 1) + ". " + s.getTitre());
            }
        });
        listeSections.getSelectionModel().selectedItemProperty().addListener((obs, a, b) -> {
            if (b != courante) {
                choisirSection(b);
            }
        });
        VBox.setVgrow(listeSections, Priority.ALWAYS);

        Button ajouter = new Button("+ Section");
        ajouter.setOnAction(e -> ajouterSection());
        Button monter = new Button("↑");
        monter.setOnAction(e -> deplacerSection(-1));
        Button descendre = new Button("↓");
        descendre.setOnAction(e -> deplacerSection(+1));
        Button supprimer = new Button("Supprimer");
        supprimer.getStyleClass().add("danger");
        supprimer.setOnAction(e -> supprimerSection());

        VBox panneau = new VBox(8, titre, listeSections, new HBox(6, ajouter, monter, descendre), supprimer);
        panneau.getStyleClass().add("panneau");
        panneau.setPrefWidth(240);
        BorderPane.setMargin(panneau, new Insets(16, 8, 20, 20));
        return panneau;
    }

    private void construireContenuSection() {
        champTitre.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        champTitre.setPromptText("Titre de la section");
        champTitre.setOnAction(e -> enregistrerTitre());
        champTitre.focusedProperty().addListener((obs, a, focus) -> {
            if (!focus) {
                enregistrerTitre();
            }
        });

        editeurTexte.setPrefHeight(260);
        attenteTexte.setOnFinished(e -> enregistrerTexte());
        // HTMLEditor n'a pas de propriété « texte » : on détecte les frappes et les clics sur la barre d'outils.
        editeurTexte.setOnKeyReleased(e -> texteChange());
        editeurTexte.setOnMouseReleased(e -> texteChange());

        Label titreMedias = new Label("Médias");
        titreMedias.getStyleClass().add("titre-bloc");
        Button ajouterFichiers = new Button("Ajouter des fichiers…");
        ajouterFichiers.setOnAction(e -> choisirFichiers());

        Label aide = new Label("Glisse ici des images (PNG, JPEG, GIF), des vidéos (MP4) ou des sons (MP3, WAV).");
        aide.getStyleClass().add("sous-titre");
        VBox zoneDepot = new VBox(8, aide, ajouterFichiers);
        zoneDepot.getStyleClass().add("zone-depot");
        brancherDepot(zoneDepot);

        VBox contenu = new VBox(12, champTitre, editeurTexte, titreMedias, tuiles, zoneDepot);
        contenu.setPadding(new Insets(0, 8, 0, 0));
        ScrollPane defilement = new ScrollPane(contenu);
        defilement.setFitToWidth(true);
        defilement.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        contenuSection = defilement;
    }

    private void brancherDepot(Region zone) {
        zone.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) {
                e.acceptTransferModes(TransferMode.COPY);
            }
            e.consume();
        });
        zone.setOnDragEntered(e -> zone.getStyleClass().add("survol"));
        zone.setOnDragExited(e -> zone.getStyleClass().remove("survol"));
        zone.setOnDragDropped(e -> {
            boolean ok = e.getDragboard().hasFiles();
            if (ok) {
                ajouterFichiers(e.getDragboard().getFiles());
            }
            e.setDropCompleted(ok);
            e.consume();
        });
    }

    // ================================================================ chargement

    private void recharger() {
        Long idCourant = courante == null ? null : courante.getId();
        contexte.taches().lancer(() -> contexte.depot().chargerComplet(projetId).orElseThrow(), p -> {
            projet = p;
            titreProjet.setText(p.getNom());
            sections.setAll(p.getSections());
            Section aChoisir = sections.stream()
                    .filter(s -> s.getId().equals(idCourant)).findFirst()
                    .orElse(sections.isEmpty() ? null : sections.get(0));
            courante = null;
            if (aChoisir != null) {
                listeSections.getSelectionModel().select(aChoisir);
            } else {
                afficherAucuneSection();
            }
        });
    }

    private void choisirSection(Section s) {
        enregistrerTexteMaintenant();
        courante = s;
        if (s == null) {
            afficherAucuneSection();
            return;
        }
        champTitre.setText(s.getTitre());
        editeurTexte.setHtmlText(s.getContenuHtml());
        texteModifie = false;
        afficherTuiles();
        zoneContenu.getChildren().setAll(contenuSection);
        FadeTransition fondu = new FadeTransition(Duration.millis(200), contenuSection);
        fondu.setFromValue(0.3);
        fondu.setToValue(1);
        fondu.play();
    }

    private void afficherAucuneSection() {
        Label vide = new Label("Ajoute une première section avec « + Section ».");
        vide.getStyleClass().add("vide");
        zoneContenu.getChildren().setAll(vide);
    }

    // ================================================================ projet

    private void modifierProjet() {
        if (projet == null) {
            return;
        }
        DialogueProjet.afficher(projet).ifPresent(p -> contexte.taches().lancer(() -> {
            contexte.depot().projets().mettreAJour(p);
            return p;
        }, maj -> {
            titreProjet.setText(maj.getNom());
            signalerEnregistre();
        }));
    }

    // ================================================================ sections

    private void ajouterSection() {
        TextInputDialog d = new TextInputDialog("Nouvelle section");
        d.setHeaderText("Titre de la section");
        d.setTitle("Nouvelle section");
        d.showAndWait().filter(t -> !t.isBlank()).ifPresent(titre -> {
            Section s = new Section(titre, "");
            s.setOrdre(sections.size());
            contexte.taches().lancer(() -> {
                contexte.depot().sections().inserer(s, projetId);
                contexte.depot().projets().toucher(projetId);
                return s;
            }, creee -> {
                sections.add(creee);
                listeSections.getSelectionModel().select(creee);
                signalerEnregistre();
            });
        });
    }

    private void deplacerSection(int sens) {
        int i = listeSections.getSelectionModel().getSelectedIndex();
        int j = i + sens;
        if (i < 0 || j < 0 || j >= sections.size()) {
            return;
        }
        Section a = sections.get(i);
        Section b = sections.get(j);
        sections.set(i, b);
        sections.set(j, a);
        a.setOrdre(j);
        b.setOrdre(i);
        listeSections.getSelectionModel().select(a);
        contexte.taches().lancer(() -> {
            contexte.depot().sections().mettreAJour(a);
            contexte.depot().sections().mettreAJour(b);
            contexte.depot().projets().toucher(projetId);
            return true;
        }, ok -> signalerEnregistre());
    }

    private void supprimerSection() {
        Section s = courante;
        if (s == null) {
            return;
        }
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION,
                "Le texte, les médias et les annotations de cette section seront supprimés.",
                ButtonType.OK, ButtonType.CANCEL);
        alerte.setHeaderText("Supprimer la section « " + s.getTitre() + " » ?");
        if (alerte.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        texteModifie = false;
        courante = null;
        sections.remove(s);
        List<Section> aRenumeroter = new ArrayList<>(sections);
        for (int k = 0; k < aRenumeroter.size(); k++) {
            aRenumeroter.get(k).setOrdre(k);
        }
        contexte.taches().lancer(() -> {
            contexte.base().transaction(c -> {
                contexte.depot().sections().supprimer(s.getId());
                for (Section autre : aRenumeroter) {
                    contexte.depot().sections().mettreAJour(autre);
                }
                return null;
            });
            contexte.depot().projets().toucher(projetId);
            return true;
        }, ok -> {
            signalerEnregistre();
            if (sections.isEmpty()) {
                afficherAucuneSection();
            } else {
                listeSections.getSelectionModel().select(0);
            }
        });
    }

    private void enregistrerTitre() {
        Section s = courante;
        String titre = champTitre.getText();
        if (s == null || titre.isBlank() || titre.trim().equals(s.getTitre())) {
            return;
        }
        s.setTitre(titre);
        listeSections.refresh();
        sauverSection(s);
    }

    private void texteChange() {
        if (courante != null) {
            texteModifie = true;
            etatEnregistrement.setText("Modification…");
            attenteTexte.playFromStart();
        }
    }

    private void enregistrerTexte() {
        Section s = courante;
        if (s != null && texteModifie) {
            texteModifie = false;
            s.setContenuHtml(editeurTexte.getHtmlText());
            sauverSection(s);
        }
    }

    /** Enregistrement immédiat, sur le thread courant : utilisé avant de changer de section ou d'écran. */
    private void enregistrerTexteMaintenant() {
        attenteTexte.stop();
        Section s = courante;
        if (s != null && texteModifie) {
            texteModifie = false;
            s.setContenuHtml(editeurTexte.getHtmlText());
            try {
                contexte.depot().sections().mettreAJour(s);
                contexte.depot().projets().toucher(projetId);
            } catch (RuntimeException e) {
                AppContexte.afficherErreur(e);
            }
        }
    }

    private void sauverSection(Section s) {
        contexte.taches().lancer(() -> {
            contexte.depot().sections().mettreAJour(s);
            contexte.depot().projets().toucher(projetId);
            return true;
        }, ok -> signalerEnregistre());
    }

    // ================================================================ médias

    private void choisirFichiers() {
        FileChooser choix = new FileChooser();
        choix.setTitle("Ajouter des médias");
        choix.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images, vidéos, sons",
                        "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.mp4", "*.m4v", "*.mp3", "*.wav", "*.m4a", "*.aac"));
        List<File> fichiers = choix.showOpenMultipleDialog(racine.getScene().getWindow());
        if (fichiers != null) {
            ajouterFichiers(fichiers);
        }
    }

    private void ajouterFichiers(List<File> fichiers) {
        Section s = courante;
        if (s == null) {
            return;
        }
        List<Media> nouveaux = new ArrayList<>();
        List<String> refuses = new ArrayList<>();
        for (File f : fichiers) {
            Formats.typeDe(f).ifPresentOrElse(type -> {
                Media m = new Media(type, f.getAbsolutePath());
                m.setOrdre(s.getMedias().size() + nouveaux.size());
                nouveaux.add(m);
            }, () -> refuses.add(f.getName()));
        }
        if (!refuses.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Formats non pris en charge : " + String.join(", ", refuses)).show();
        }
        if (nouveaux.isEmpty()) {
            return;
        }
        contexte.taches().lancer(() -> {
            contexte.base().transaction(c -> {
                for (Media m : nouveaux) {
                    contexte.depot().medias().inserer(m, s.getId());
                }
                return null;
            });
            contexte.depot().projets().toucher(projetId);
            return nouveaux;
        }, ajoutes -> {
            s.getMedias().addAll(ajoutes);
            if (s == courante) {
                afficherTuiles();
            }
            signalerEnregistre();
        });
    }

    private void afficherTuiles() {
        tuiles.getChildren().clear();
        if (courante == null) {
            return;
        }
        for (Media m : courante.getMedias()) {
            tuiles.getChildren().add(tuile(m));
        }
    }

    private VBox tuile(Media m) {
        File fichier = new File(m.getChemin());
        StackPane apercu = new StackPane();
        apercu.setPrefSize(LARGEUR_VIGNETTE, HAUTEUR_VIGNETTE);
        apercu.setMaxSize(LARGEUR_VIGNETTE, HAUTEUR_VIGNETTE);
        apercu.setStyle("-fx-background-color: #2a2a2a; -fx-background-radius: 6;");
        if (m.getType() == TypeMedia.IMAGE && fichier.exists()) {
            ImageView iv = new ImageView(new Image(fichier.toURI().toString(),
                    LARGEUR_VIGNETTE, HAUTEUR_VIGNETTE, true, true, true));
            apercu.getChildren().add(iv);
        } else {
            Label icone = new Label(m.getType() == TypeMedia.VIDEO ? "▶" : m.getType() == TypeMedia.AUDIO ? "♪" : "▣");
            icone.setStyle("-fx-text-fill: white; -fx-font-size: 28px;");
            apercu.getChildren().add(icone);
        }

        boolean annotable = m.getType() != TypeMedia.AUDIO;
        Label type = new Label(Formats.libelle(m.getType())
                + (annotable ? "  ·  " + m.getAnnotations().size() + " annotation(s)" : ""));
        type.getStyleClass().add("type-media");
        Label nom = new Label(fichier.getName());
        nom.setMaxWidth(LARGEUR_VIGNETTE);

        HBox actions = new HBox(4);
        actions.setAlignment(Pos.CENTER);
        if (annotable) {
            Button annoter = new Button("Annoter");
            annoter.getStyleClass().add("principal");
            annoter.setDisable(!fichier.exists());
            annoter.setOnAction(e -> {
                enregistrerTexteMaintenant();
                navigateur.ouvrir(new EcranLecteur(contexte, navigateur, m));
            });
            actions.getChildren().add(annoter);
        }
        Button gauche = new Button("◀");
        gauche.getStyleClass().add("discret");
        gauche.setOnAction(e -> deplacerMedia(m, -1));
        Button droite = new Button("▶");
        droite.getStyleClass().add("discret");
        droite.setOnAction(e -> deplacerMedia(m, +1));
        Button retirer = new Button("Retirer");
        retirer.getStyleClass().addAll("discret", "danger");
        retirer.setOnAction(e -> retirerMedia(m));
        actions.getChildren().addAll(gauche, droite, retirer);

        VBox t = new VBox(apercu, type, nom, actions);
        if (!fichier.exists()) {
            Label manquant = new Label("Fichier introuvable");
            manquant.getStyleClass().add("introuvable");
            t.getChildren().add(2, manquant);
        }
        t.getStyleClass().add("tuile-media");
        t.setPrefWidth(LARGEUR_VIGNETTE + 20);
        return t;
    }

    private void deplacerMedia(Media m, int sens) {
        Section s = courante;
        List<Media> medias = s.getMedias();
        int i = medias.indexOf(m);
        int j = i + sens;
        if (i < 0 || j < 0 || j >= medias.size()) {
            return;
        }
        Media autre = medias.get(j);
        medias.set(i, autre);
        medias.set(j, m);
        m.setOrdre(j);
        autre.setOrdre(i);
        afficherTuiles();
        contexte.taches().lancer(() -> {
            contexte.depot().medias().mettreAJour(m);
            contexte.depot().medias().mettreAJour(autre);
            contexte.depot().projets().toucher(projetId);
            return true;
        }, ok -> signalerEnregistre());
    }

    private void retirerMedia(Media m) {
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION,
                "Le fichier reste sur le disque. Ses annotations et marqueurs seront supprimés.",
                ButtonType.OK, ButtonType.CANCEL);
        alerte.setHeaderText("Retirer « " + new File(m.getChemin()).getName() + " » de la section ?");
        if (alerte.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        Section s = courante;
        s.getMedias().remove(m);
        List<Media> restants = new ArrayList<>(s.getMedias());
        for (int k = 0; k < restants.size(); k++) {
            restants.get(k).setOrdre(k);
        }
        afficherTuiles();
        contexte.taches().lancer(() -> {
            contexte.base().transaction(c -> {
                contexte.depot().medias().supprimer(m.getId());
                for (Media r : restants) {
                    contexte.depot().medias().mettreAJour(r);
                }
                return null;
            });
            contexte.depot().projets().toucher(projetId);
            return true;
        }, ok -> signalerEnregistre());
    }

    // ================================================================ état

    private void signalerEnregistre() {
        etatEnregistrement.setText("Enregistré");
        etatEnregistrement.setOpacity(1);
        FadeTransition f = new FadeTransition(Duration.millis(1200), etatEnregistrement);
        f.setDelay(Duration.millis(1500));
        f.setToValue(0.4);
        f.play();
    }
}
