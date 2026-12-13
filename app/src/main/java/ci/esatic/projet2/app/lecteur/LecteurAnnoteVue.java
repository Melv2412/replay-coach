package ci.esatic.projet2.app.lecteur;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.LongConsumer;

import ci.esatic.projet2.app.annotation.CalqueAnnotations;
import ci.esatic.projet2.core.calcul.Interpolateur;
import ci.esatic.projet2.core.calcul.ModeInterpolation;
import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.SourceMarqueur;
import ci.esatic.projet2.core.modele.TypeAnnotation;
import ci.esatic.projet2.ia.Chaine;
import ci.esatic.projet2.ia.DetecteurMoveNet;
import ci.esatic.projet2.ia.DetecteurPosture;
import ci.esatic.projet2.ia.Posture;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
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
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Lecteur vidéo avec calque d'annotations (étape 8). Composant réutilisable par les écrans de l'étape 4.
 *
 * Édition d'une annotation (vidéo en pause) :
 *  - clic sur la vidéo : ajoute un point ; glisser une poignée : la déplace ; double-clic sur une poignée : la retire ;
 *  - « Image clé ici » : enregistre la position des points à l'instant affiché ;
 *  - entre deux images clés, la position est interpolée (linéaire ou lissée).
 *
 * Les poignées pleines indiquent qu'on est exactement sur une image clé.
 *
 * Assistance IA : « Détecter (IA) » analyse l'image affichée (modèle de posture MoveNet, exécuté en local)
 * et propose les points d'une chaîne du corps (bras, jambe). L'entraîneur les ajuste puis les valide
 * avec « Image clé ici » : l'IA propose, l'humain décide.
 */
public final class LecteurAnnoteVue extends BorderPane implements EditeurAnnotations {

    private static final double LARGEUR_VIDEO = 800;
    private static final double HAUTEUR_VIDEO = 450;
    private static final long PAS_IMAGE_MS = 33; // ~ 1 image à 30 images/s
    private static final long TOLERANCE_MS = 20;

    // vidéo
    private final MediaView vue = new MediaView();
    private final CalqueAnnotations calque = new CalqueAnnotations();
    private final Slider barreTemps = new Slider();
    private final Canvas frise = new Canvas(LARGEUR_VIDEO, 18);
    private final Label labelTemps = new Label("--:--.---");
    private final Button boutonLecture = new Button("Lecture");
    private MediaPlayer lecteur;
    private boolean deplacementBarre;
    private long dernierTempsDessine = -1;
    private boolean aRedessiner = true;

    // annotations
    private final ObservableList<Annotation> annotations = FXCollections.observableArrayList();
    private final List<Annotation> supprimees = new ArrayList<>();
    private final ListView<Annotation> liste = new ListView<>(annotations);
    private final ColorPicker choixCouleur = new ColorPicker(Color.web("#FF3B30"));
    private final Slider choixEpaisseur = new Slider(1, 12, 4);
    private final ComboBox<ModeInterpolation> choixMode = new ComboBox<>();
    private final Label labelEtat = new Label();
    private final BooleanProperty modifie = new SimpleBooleanProperty(false);
    private Annotation selection;
    private final List<Point> edition = new ArrayList<>();
    private boolean editionNonEnregistree;
    private int poigneeDeplacee = -1;
    private boolean editionActive = true;
    private VBox zoneBas;
    private LongConsumer ecouteurTemps;

    // marqueurs
    private static final long TOLERANCE_MARQUEUR_MS = 40;
    private final ObservableList<Marqueur> marqueurs = FXCollections.observableArrayList();
    private final List<Marqueur> marqueursSupprimes = new ArrayList<>();
    private final MenuButton menuMarqueurs = new MenuButton("Marqueurs");

    // anti-aliasing
    private final CheckBox caseAntialiasing = new CheckBox("Anti-aliasing");

    // zoom
    private static final double LARGEUR_ZOOM = 480;
    private final ToggleButton boutonZoom = new ToggleButton("Zoom");
    private final List<FenetreZoom> zooms = new ArrayList<>();
    private double[] rectangleZoom; // x0, y0, x1, y1 en pixels du calque, pendant la sélection
    private javafx.scene.Node panneauEdition;

    // assistance IA (détection de posture)
    private final ComboBox<Chaine> choixChaine = new ComboBox<>();
    private final Button boutonPosture = new Button("Détecter (IA)");
    /** Un seul thread pour le modèle : chargé une fois, utilisé et fermé toujours depuis ce thread. */
    private final ExecutorService executeurIa = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ia-posture");
        t.setDaemon(true);
        return t;
    });
    private DetecteurPosture detecteur; // accédé uniquement depuis executeurIa

    public LecteurAnnoteVue() {
        construireZoneVideo();
        construireBarreLecture();
        construirePanneauAnnotations();
        majMenuMarqueurs();
        brancherSouris();
        demarrerBoucleAffichage();
        setPadding(new Insets(12));
        setStyle("-fx-background-color: #fafafa;");
        afficherEtat("Ouvre une vidéo pour commencer.");
    }

    // ================================================================ API publique

    @Override
    public Region vue() {
        return this;
    }

    @Override
    public Optional<Long> dureeConnueMs() {
        return getDuree().filter(d -> !d.isUnknown()).map(d -> (long) d.toMillis());
    }

    /** Charge une vidéo et ses annotations existantes. */
    @Override
    public void charger(File fichier, List<Annotation> existantes) {
        fermerZooms();
        if (lecteur != null) {
            lecteur.dispose();
        }
        annotations.setAll(existantes);
        supprimees.clear();
        marqueurs.clear();
        marqueursSupprimes.clear();
        majMenuMarqueurs();
        selectionner(null);
        modifie.set(false);

        Media media = new Media(fichier.toURI().toString());
        lecteur = new MediaPlayer(media);
        vue.setMediaPlayer(lecteur);
        lecteur.setOnReady(() -> {
            barreTemps.setMax(media.getDuration().toMillis());
            barreTemps.setDisable(false);
            aRedessiner = true;
            if (editionActive) {
                afficherEtat("Choisis « Nouvelle courbe » ou « Nouveaux points », mets en pause et clique sur la vidéo.");
            }
        });
        lecteur.setOnEndOfMedia(() -> {
            lecteur.pause();
            boutonLecture.setText("Lecture");
        });
        lecteur.setOnError(() -> afficherEtat("Erreur de lecture : " + lecteur.getError().getMessage()));
    }

    @Override
    public void chargerMarqueurs(List<Marqueur> liste) {
        marqueurs.setAll(liste);
        marqueurs.sort((a, b) -> Long.compare(a.getTempsMs(), b.getTempsMs()));
        majMenuMarqueurs();
        aRedessiner = true;
    }

    @Override
    public List<Marqueur> getMarqueurs() {
        return List.copyOf(marqueurs);
    }

    @Override
    public List<Marqueur> getMarqueursSupprimes() {
        return List.copyOf(marqueursSupprimes);
    }

    @Override
    public List<Annotation> getAnnotations() {
        return List.copyOf(annotations);
    }

    /** Annotations déjà enregistrées en base que l'utilisateur a supprimées depuis le dernier enregistrement. */
    @Override
    public List<Annotation> getAnnotationsSupprimees() {
        return List.copyOf(supprimees);
    }

    /** Vrai s'il y a des changements non enregistrés en base. */
    @Override
    public BooleanProperty modifieProperty() {
        return modifie;
    }

    /** À appeler après un enregistrement réussi. */
    @Override
    public void marquerEnregistre() {
        supprimees.clear();
        marqueursSupprimes.clear();
        modifie.set(false);
        liste.refresh();
    }

    /**
     * Active ou non les outils d'édition. Désactivé (mode apprenant) : les annotations sont
     * seulement affichées pendant la lecture, sans panneau ni poignées.
     */
    @Override
    public void setEditionActive(boolean active) {
        this.editionActive = active;
        setRight(active ? panneauEdition : null);
        if (!active) {
            selectionner(null);
            afficherEtat("");
        }
        aRedessiner = true;
    }

    /** Ajoute un composant juste sous la vidéo (par exemple les courbes du capteur). */
    public void ajouterSousLaVideo(javafx.scene.Node composant) {
        zoneBas.getChildren().add(0, composant);
    }

    /** Appelé à chaque image affichée avec l'instant de la vidéo (pour synchroniser d'autres composants). */
    public void setEcouteurTemps(LongConsumer ecouteur) {
        this.ecouteurTemps = ecouteur;
        aRedessiner = true;
    }

    /** Instant affiché, en ms. */
    public long tempsActuelMs() {
        return tempsCourant();
    }

    /** Ajoute des marqueurs (par exemple les appuis sur le bouton du capteur) ; à enregistrer ensuite. */
    public void ajouterMarqueurs(List<Marqueur> nouveaux) {
        if (nouveaux.isEmpty()) {
            return;
        }
        marqueurs.addAll(nouveaux);
        marqueurs.sort((a, b) -> Long.compare(a.getTempsMs(), b.getTempsMs()));
        majMenuMarqueurs();
        changement();
    }

    public Optional<Duration> getDuree() {
        return lecteur == null ? Optional.empty() : Optional.ofNullable(lecteur.getMedia().getDuration());
    }

    @Override
    public void fermer() {
        fermerZooms();
        if (lecteur != null) {
            lecteur.dispose();
        }
        executeurIa.execute(() -> {
            if (detecteur != null) {
                detecteur.close();
                detecteur = null;
            }
        });
    }

    // ================================================================ construction

    private void construireZoneVideo() {
        vue.setFitWidth(LARGEUR_VIDEO);
        vue.setFitHeight(HAUTEUR_VIDEO);
        vue.setPreserveRatio(true);

        // Le calque prend exactement la taille de l'image affichée (et non de la zone noire autour).
        vue.layoutBoundsProperty().addListener((obs, a, b) -> {
            calque.setWidth(b.getWidth());
            calque.setHeight(b.getHeight());
            aRedessiner = true;
        });

        StackPane image = new StackPane(vue, calque);
        StackPane cadre = new StackPane(image);
        cadre.setMinSize(LARGEUR_VIDEO, HAUTEUR_VIDEO);
        cadre.setPrefSize(LARGEUR_VIDEO, HAUTEUR_VIDEO);
        cadre.setStyle("-fx-background-color: #111111;");
        image.setMaxSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);
        setCenter(cadre);
    }

    private void construireBarreLecture() {
        boutonLecture.setOnAction(e -> basculerLecture());
        Button imagePrec = new Button("−1 image");
        imagePrec.setOnAction(e -> decaler(-PAS_IMAGE_MS));
        Button imageSuiv = new Button("+1 image");
        imageSuiv.setOnAction(e -> decaler(PAS_IMAGE_MS));

        ComboBox<Double> vitesse = new ComboBox<>(FXCollections.observableArrayList(0.25, 0.5, 1.0, 2.0));
        vitesse.setValue(1.0);
        vitesse.setOnAction(e -> {
            if (lecteur != null) {
                lecteur.setRate(vitesse.getValue());
            }
        });

        barreTemps.setDisable(true);
        barreTemps.setOnMousePressed(e -> deplacementBarre = true);
        barreTemps.setOnMouseReleased(e -> {
            deplacementBarre = false;
            allerA((long) barreTemps.getValue());
        });
        HBox.setHgrow(barreTemps, Priority.ALWAYS);
        labelTemps.setMinWidth(80);

        boutonZoom.setOnAction(e -> {
            if (boutonZoom.isSelected()) {
                afficherEtat("Zoom : trace un rectangle sur la vidéo. Tu peux ouvrir plusieurs zooms.");
            }
        });
        HBox ligne = new HBox(8, boutonLecture, imagePrec, imageSuiv, new Label("Vitesse"), vitesse, boutonZoom,
                barreTemps, labelTemps);
        ligne.setAlignment(Pos.CENTER_LEFT);
        Button marqueurPrec = new Button("◀ Marqueur");
        marqueurPrec.setOnAction(e -> sauterMarqueur(-1));
        Button marqueurSuiv = new Button("Marqueur ▶");
        marqueurSuiv.setOnAction(e -> sauterMarqueur(+1));
        caseAntialiasing.setSelected(true);
        caseAntialiasing.setOnAction(e -> {
            calque.setAntialiasing(caseAntialiasing.isSelected());
            aRedessiner = true;
        });
        Region espaceMarqueurs = new Region();
        HBox.setHgrow(espaceMarqueurs, Priority.ALWAYS);
        HBox ligneMarqueurs = new HBox(8, marqueurPrec, menuMarqueurs, marqueurSuiv, espaceMarqueurs, caseAntialiasing);
        ligneMarqueurs.setAlignment(Pos.CENTER_LEFT);

        labelEtat.setStyle("-fx-text-fill: #666666;");
        VBox bas = new VBox(6, frise, ligne, ligneMarqueurs, labelEtat);
        zoneBas = bas;
        bas.setPadding(new Insets(8, 0, 0, 0));
        setBottom(bas);
    }

    private void construirePanneauAnnotations() {
        Button nouvelleCourbe = new Button("Nouvelle courbe");
        nouvelleCourbe.setOnAction(e -> creer(TypeAnnotation.COURBE));
        Button nouveauxPoints = new Button("Nouveaux points");
        nouveauxPoints.setOnAction(e -> creer(TypeAnnotation.POINT));

        Button imageCle = new Button("Image clé ici");
        imageCle.setOnAction(e -> enregistrerImageCle());
        Button supprimerImageCle = new Button("Supprimer l'image clé");
        supprimerImageCle.setOnAction(e -> supprimerImageCle());
        Button clePrec = new Button("◀ Image clé");
        clePrec.setOnAction(e -> sauterImageCle(-1));
        Button cleSuiv = new Button("Image clé ▶");
        cleSuiv.setOnAction(e -> sauterImageCle(+1));
        Button supprimerAnnotation = new Button("Supprimer l'annotation");
        supprimerAnnotation.setOnAction(e -> supprimerSelection());

        choixCouleur.setOnAction(e -> {
            if (selection != null) {
                selection.setCouleur(versHex(choixCouleur.getValue()));
                changement();
            }
        });
        choixEpaisseur.valueProperty().addListener((obs, a, b) -> {
            if (selection != null && Math.abs(selection.getEpaisseur() - b.doubleValue()) > 1e-6) {
                selection.setEpaisseur(b.doubleValue());
                changement();
            }
        });
        choixChaine.getItems().addAll(Chaine.values());
        choixChaine.setValue(Chaine.BRAS_DROIT);
        choixChaine.setPrefWidth(140);
        boutonPosture.setOnAction(e -> detecterPosture());
        boutonPosture.setTooltip(new Tooltip("Place automatiquement les points de la partie du corps choisie "
                + "sur l'image affichée. Ajuste-les si besoin, puis « Image clé ici »."));

        choixMode.getItems().addAll(ModeInterpolation.values());
        choixMode.setValue(calque.getMode());
        choixMode.setOnAction(e -> {
            calque.setMode(choixMode.getValue());
            editionNonEnregistree = false;
            aRedessiner = true;
        });

        liste.setPrefWidth(230);
        liste.setPrefHeight(180);
        liste.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Annotation a, boolean vide) {
                super.updateItem(a, vide);
                if (vide || a == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    int n = annotations.indexOf(a) + 1;
                    setText((a.getType() == TypeAnnotation.COURBE ? "Courbe " : "Points ") + n
                            + "  ·  " + a.getImagesCles().size() + " image(s) clé(s)");
                    javafx.scene.shape.Circle pastille = new javafx.scene.shape.Circle(5, Color.web(a.getCouleur()));
                    setGraphic(pastille);
                }
            }
        });
        liste.getSelectionModel().selectedItemProperty().addListener((obs, a, b) -> {
            if (b != selection) {
                selectionner(b);
            }
        });

        Button ajouterMarqueur = new Button("+ Marqueur ici");
        ajouterMarqueur.setOnAction(e -> ajouterMarqueur());
        Button renommerMarqueur = new Button("Renommer");
        renommerMarqueur.setOnAction(e -> renommerMarqueur());
        Button supprimerMarqueur = new Button("Supprimer");
        supprimerMarqueur.setOnAction(e -> supprimerMarqueur());

        VBox panneau = new VBox(8,
                titre("Marqueurs"), new HBox(6, ajouterMarqueur, renommerMarqueur, supprimerMarqueur),
                new Separator(),
                titre("Annotations"), liste,
                new HBox(6, nouvelleCourbe, nouveauxPoints),
                new Separator(),
                titre("Annotation sélectionnée"),
                new HBox(6, new Label("Couleur"), choixCouleur),
                new HBox(6, new Label("Épaisseur"), choixEpaisseur),
                imageCle, supprimerImageCle,
                new HBox(6, clePrec, cleSuiv),
                supprimerAnnotation,
                new Separator(),
                titre("Interpolation"), choixMode,
                new Separator(),
                titre("Assistance IA (posture)"), new HBox(6, choixChaine, boutonPosture));
        panneau.setPadding(new Insets(0, 0, 0, 12));
        panneau.setPrefWidth(250);
        panneauEdition = panneau;
        setRight(panneau);
    }

    private static Label titre(String texte) {
        Label l = new Label(texte);
        l.setStyle("-fx-font-weight: bold;");
        return l;
    }

    // ================================================================ lecture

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

    private boolean enLecture() {
        return lecteur != null && lecteur.getStatus() == MediaPlayer.Status.PLAYING;
    }

    private long tempsCourant() {
        return lecteur == null ? 0 : (long) lecteur.getCurrentTime().toMillis();
    }

    private void allerA(long tMs) {
        if (lecteur == null) {
            return;
        }
        long max = (long) lecteur.getMedia().getDuration().toMillis();
        lecteur.seek(Duration.millis(Math.max(0, Math.min(max, tMs))));
        editionNonEnregistree = false;
        aRedessiner = true;
    }

    private void decaler(long deltaMs) {
        if (lecteur != null) {
            lecteur.pause();
            boutonLecture.setText("Lecture");
            allerA(tempsCourant() + deltaMs);
        }
    }

    /** Boucle appelée à chaque image de l'écran : synchronise le calque avec la vidéo. */
    private void demarrerBoucleAffichage() {
        new AnimationTimer() {
            @Override
            public void handle(long maintenant) {
                if (lecteur == null) {
                    return;
                }
                long t = tempsCourant();
                if (t == dernierTempsDessine && !aRedessiner) {
                    return;
                }
                if (t != dernierTempsDessine) {
                    editionNonEnregistree = editionNonEnregistree && !enLecture();
                }
                dernierTempsDessine = t;
                aRedessiner = false;

                if (selection != null && !editionNonEnregistree) {
                    edition.clear();
                    edition.addAll(Interpolateur.pointsA(selection.getImagesCles(), t, calque.getMode()));
                }
                calque.redessiner(annotations, t, selection, edition);
                dessinerRectangleZoom();
                for (FenetreZoom z : zooms) {
                    z.redessiner(t);
                }
                if (!deplacementBarre) {
                    barreTemps.setValue(t);
                }
                labelTemps.setText(formater(t));
                dessinerFrise(t);
                if (ecouteurTemps != null) {
                    ecouteurTemps.accept(t);
                }
            }
        }.start();
    }

    // ================================================================ édition à la souris

    private void brancherSouris() {
        calque.setOnMousePressed(e -> {
            if (boutonZoom.isSelected() && lecteur != null) {
                rectangleZoom = new double[] {e.getX(), e.getY(), e.getX(), e.getY()};
                aRedessiner = true;
                return;
            }
            if (!editionActive || selection == null || lecteur == null || e.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (enLecture()) {
                afficherEtat("Mets la vidéo en pause pour modifier l'annotation.");
                return;
            }
            int i = calque.poigneeSous(edition, e.getX(), e.getY());
            if (i >= 0 && e.getClickCount() == 2) {
                edition.remove(i);
                poigneeDeplacee = -1;
            } else if (i >= 0) {
                poigneeDeplacee = i;
            } else {
                edition.add(calque.versRelatif(e.getX(), e.getY()));
                poigneeDeplacee = edition.size() - 1;
            }
            modificationEnCours();
        });
        calque.setOnMouseDragged(e -> {
            if (rectangleZoom != null) {
                rectangleZoom[2] = Math.max(0, Math.min(calque.getWidth(), e.getX()));
                rectangleZoom[3] = Math.max(0, Math.min(calque.getHeight(), e.getY()));
                aRedessiner = true;
                return;
            }
            if (poigneeDeplacee >= 0 && poigneeDeplacee < edition.size()) {
                edition.set(poigneeDeplacee, calque.versRelatif(e.getX(), e.getY()));
                modificationEnCours();
            }
        });
        calque.setOnMouseReleased(e -> {
            poigneeDeplacee = -1;
            if (rectangleZoom != null) {
                ouvrirZoom(rectangleZoom);
                rectangleZoom = null;
                boutonZoom.setSelected(false);
                aRedessiner = true;
            }
        });
    }

    private void modificationEnCours() {
        editionNonEnregistree = true;
        aRedessiner = true;
        afficherEtat("Points modifiés à " + formater(tempsCourant()) + " : clique « Image clé ici » pour les enregistrer.");
    }

    // ================================================================ actions sur les annotations

    private void creer(TypeAnnotation type) {
        if (lecteur == null) {
            return;
        }
        long fin = (long) lecteur.getMedia().getDuration().toMillis();
        long debut = Math.min(tempsCourant(), fin);
        Annotation a = new Annotation(type, versHex(choixCouleur.getValue()), choixEpaisseur.getValue(), debut, fin);
        annotations.add(a);
        selectionner(a);
        liste.getSelectionModel().select(a);
        changement();
        if (enLecture()) {
            basculerLecture();
        }
        afficherEtat("Clique sur la vidéo pour placer les points, puis « Image clé ici ».");
    }

    private void selectionner(Annotation a) {
        selection = a;
        edition.clear();
        editionNonEnregistree = false;
        if (a != null) {
            choixCouleur.setValue(Color.web(a.getCouleur()));
            choixEpaisseur.setValue(a.getEpaisseur());
        } else {
            liste.getSelectionModel().clearSelection();
        }
        aRedessiner = true;
    }

    private void enregistrerImageCle() {
        if (selection == null || edition.isEmpty()) {
            afficherEtat("Sélectionne une annotation et place au moins un point.");
            return;
        }
        long t = tempsCourant();
        if (t < selection.getDebutMs()) {
            selection.definirIntervalle(t, selection.getFinMs());
        }
        selection.ajouterImageCle(new ImageCle(t, new ArrayList<>(edition)));
        editionNonEnregistree = false;
        changement();
        afficherEtat("Image clé enregistrée à " + formater(t) + ". Avance dans la vidéo, déplace les points, recommence.");
    }

    private void supprimerImageCle() {
        if (selection == null) {
            return;
        }
        long t = tempsCourant();
        boolean retiree = selection.getImagesCles().removeIf(ic -> Math.abs(ic.getTempsMs() - t) <= TOLERANCE_MS);
        if (retiree) {
            editionNonEnregistree = false;
            changement();
            afficherEtat("Image clé supprimée.");
        } else {
            afficherEtat("Aucune image clé à cet instant (utilise ◀ / ▶ pour t'y placer).");
        }
    }

    private void sauterImageCle(int sens) {
        if (selection == null || selection.getImagesCles().isEmpty()) {
            return;
        }
        long t = tempsCourant();
        List<ImageCle> ic = selection.getImagesCles();
        Optional<ImageCle> cible = sens > 0
                ? ic.stream().filter(k -> k.getTempsMs() > t + TOLERANCE_MS).findFirst()
                : ic.stream().filter(k -> k.getTempsMs() < t - TOLERANCE_MS).reduce((a, b) -> b);
        cible.ifPresent(k -> {
            if (enLecture()) {
                basculerLecture();
            }
            allerA(k.getTempsMs());
        });
    }

    private void supprimerSelection() {
        if (selection == null) {
            return;
        }
        if (selection.getId() != null) {
            supprimees.add(selection);
        }
        annotations.remove(selection);
        selectionner(null);
        changement();
    }

    private void changement() {
        modifie.set(true);
        aRedessiner = true;
        liste.refresh();
    }

    // ================================================================ assistance IA

    /** Capture l'image affichée et la confie au modèle, sans bloquer l'interface. */
    private void detecterPosture() {
        if (lecteur == null) {
            return;
        }
        if (enLecture()) {
            basculerLecture();
        }
        // Un zoom ouvert cadre l'athlète : l'IA n'analyse que cette zone, à la résolution du zoom.
        // Sinon, avec plusieurs joueurs dans le champ, le modèle (une seule personne) peut choisir le mauvais.
        FenetreZoom cadre = zooms.isEmpty() ? null : zooms.get(zooms.size() - 1);
        double[] zoneRel = cadre == null ? new double[] {0, 0, 1, 1} : cadre.zoneRelative();
        WritableImage image = (cadre == null ? vue : cadre.vueZoom).snapshot(null, null);
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int[] argb = new int[w * h];
        image.getPixelReader().getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), argb, 0, w);
        Chaine chaine = choixChaine.getValue();
        boutonPosture.setDisable(true);
        afficherEtat("IA : analyse " + (cadre == null ? "de l'image" : "de la zone du zoom")
                + "… (la première fois, chargement du modèle)");
        CompletableFuture.supplyAsync(() -> {
            if (detecteur == null) {
                detecteur = DetecteurMoveNet.charger();
            }
            return detecteur.detecter(argb, w, h).dansZone(zoneRel[0], zoneRel[1], zoneRel[2], zoneRel[3]);
        }, executeurIa).whenComplete((posture, erreur) -> Platform.runLater(() -> {
            boutonPosture.setDisable(false);
            if (erreur != null) {
                Throwable cause = erreur.getCause() != null ? erreur.getCause() : erreur;
                if (cause instanceof LinkageError) {
                    boutonPosture.setDisable(true); // bibliothèque native absente : inutile de réessayer
                }
                afficherEtat("IA indisponible sur ce poste (" + cause.getMessage() + "). Place les points à la main.");
            } else {
                appliquerPosture(posture, chaine);
            }
        }));
    }

    private void appliquerPosture(Posture posture, Chaine chaine) {
        double confiance = posture.confiance(chaine);
        Optional<List<Point>> points = posture.points(chaine, Posture.SEUIL_PAR_DEFAUT);
        if (points.isEmpty()) {
            afficherEtat(String.format(Locale.FRANCE, "IA : pas de %s reconnu avec assez de confiance (%.2f). "
                    + "Place les points à la main.", chaine.toString().toLowerCase(Locale.FRANCE), confiance));
            return;
        }
        if (selection == null) {
            creer(TypeAnnotation.COURBE);
        }
        edition.clear();
        edition.addAll(points.get());
        modificationEnCours();
        afficherEtat(String.format(Locale.FRANCE, "IA : %s détecté (confiance %.2f). Ajuste les points si besoin, "
                + "puis « Image clé ici ».", chaine.toString().toLowerCase(Locale.FRANCE), confiance));
    }

    // ================================================================ marqueurs

    private void ajouterMarqueur() {
        if (lecteur == null) {
            return;
        }
        if (enLecture()) {
            basculerLecture();
        }
        long t = tempsCourant();
        TextInputDialog d = new TextInputDialog("Marqueur " + (marqueurs.size() + 1));
        d.setTitle("Nouveau marqueur");
        d.setHeaderText("Marqueur à " + formater(t) + " (ex. : Préparation, Impulsion, Lâcher)");
        d.showAndWait().ifPresent(libelle -> {
            Marqueur m = new Marqueur(t, libelle, SourceMarqueur.MANUEL);
            marqueurs.add(m);
            marqueurs.sort((a, b) -> Long.compare(a.getTempsMs(), b.getTempsMs()));
            majMenuMarqueurs();
            changement();
            afficherEtat("Marqueur « " + m.getLibelle() + " » ajouté à " + formater(t) + ".");
        });
    }

    /** Marqueur situé à l'instant affiché (à quelques ms près), s'il y en a un. */
    private Optional<Marqueur> marqueurIci() {
        long t = tempsCourant();
        return marqueurs.stream().filter(m -> Math.abs(m.getTempsMs() - t) <= TOLERANCE_MARQUEUR_MS).findFirst();
    }

    private void renommerMarqueur() {
        marqueurIci().ifPresentOrElse(m -> {
            TextInputDialog d = new TextInputDialog(m.getLibelle());
            d.setTitle("Renommer le marqueur");
            d.setHeaderText("Nouveau nom");
            d.showAndWait().ifPresent(libelle -> {
                m.setLibelle(libelle);
                majMenuMarqueurs();
                changement();
            });
        }, () -> afficherEtat("Place-toi sur un marqueur (◀ / ▶ ou menu « Marqueurs ») pour le renommer."));
    }

    private void supprimerMarqueur() {
        marqueurIci().ifPresentOrElse(m -> {
            if (m.getId() != null) {
                marqueursSupprimes.add(m);
            }
            marqueurs.remove(m);
            majMenuMarqueurs();
            changement();
            afficherEtat("Marqueur « " + m.getLibelle() + " » supprimé.");
        }, () -> afficherEtat("Place-toi sur un marqueur (◀ / ▶ ou menu « Marqueurs ») pour le supprimer."));
    }

    private void sauterMarqueur(int sens) {
        if (marqueurs.isEmpty()) {
            return;
        }
        long t = tempsCourant();
        Optional<Marqueur> cible = sens > 0
                ? marqueurs.stream().filter(m -> m.getTempsMs() > t + TOLERANCE_MARQUEUR_MS).findFirst()
                : marqueurs.stream().filter(m -> m.getTempsMs() < t - TOLERANCE_MARQUEUR_MS).reduce((a, b) -> b);
        cible.ifPresent(this::allerAuMarqueur);
    }

    private void allerAuMarqueur(Marqueur m) {
        if (enLecture()) {
            basculerLecture();
        }
        allerA(m.getTempsMs());
        afficherEtat("Marqueur « " + m.getLibelle() + " » (" + formater(m.getTempsMs()) + ").");
    }

    private void majMenuMarqueurs() {
        menuMarqueurs.getItems().clear();
        for (Marqueur m : marqueurs) {
            MenuItem item = new MenuItem(formater(m.getTempsMs()) + "   " + m.getLibelle());
            item.setOnAction(e -> allerAuMarqueur(m));
            menuMarqueurs.getItems().add(item);
        }
        menuMarqueurs.setText("Marqueurs (" + marqueurs.size() + ")");
        menuMarqueurs.setDisable(marqueurs.isEmpty());
    }

    // ================================================================ zoom

    private void dessinerRectangleZoom() {
        if (rectangleZoom == null) {
            return;
        }
        GraphicsContext g = calque.getGraphicsContext2D();
        double x = Math.min(rectangleZoom[0], rectangleZoom[2]);
        double y = Math.min(rectangleZoom[1], rectangleZoom[3]);
        g.setStroke(Color.WHITE);
        g.setLineWidth(1.5);
        g.setLineDashes(6, 4);
        g.strokeRect(x, y, Math.abs(rectangleZoom[2] - rectangleZoom[0]), Math.abs(rectangleZoom[3] - rectangleZoom[1]));
        g.setLineDashes((double[]) null);
    }

    /** Ouvre une fenêtre qui affiche la zone choisie, branchée sur le MÊME lecteur (donc synchronisée). */
    private void ouvrirZoom(double[] r) {
        double largeur = Math.abs(r[2] - r[0]);
        double hauteur = Math.abs(r[3] - r[1]);
        if (largeur < 12 || hauteur < 12 || lecteur == null) {
            return;
        }
        javafx.scene.media.Media media = lecteur.getMedia();
        double echelle = media.getWidth() / calque.getWidth(); // pixels vidéo par pixel affiché
        Rectangle2D zone = new Rectangle2D(Math.min(r[0], r[2]) * echelle, Math.min(r[1], r[3]) * echelle,
                largeur * echelle, hauteur * echelle);
        FenetreZoom z = new FenetreZoom(zone, zooms.size() + 1);
        zooms.add(z);
        aRedessiner = true;
    }

    private void fermerZooms() {
        new ArrayList<>(zooms).forEach(z -> z.fenetre.close());
        zooms.clear();
    }

    /** Fenêtre de zoom : la vidéo recadrée et ses annotations, à la même échelle. */
    private final class FenetreZoom {

        private final Stage fenetre = new Stage();
        private final Canvas dessin;
        private final Rectangle2D zone;
        private final MediaView vueZoom;

        FenetreZoom(Rectangle2D zone, int numero) {
            this.zone = zone;
            vueZoom = new MediaView(lecteur);
            vueZoom.setViewport(zone);
            vueZoom.setPreserveRatio(true);
            vueZoom.setFitWidth(LARGEUR_ZOOM);
            double hauteur = LARGEUR_ZOOM * zone.getHeight() / zone.getWidth();
            dessin = new Canvas(LARGEUR_ZOOM, hauteur);
            StackPane racine = new StackPane(vueZoom, dessin);
            racine.setStyle("-fx-background-color: black;");
            fenetre.setTitle("Zoom " + numero);
            fenetre.setScene(new Scene(racine));
            if (getScene() != null) {
                fenetre.initOwner(getScene().getWindow());
            }
            fenetre.setOnHidden(e -> zooms.remove(this));
            fenetre.show();
        }

        /** Zone (x, y, largeur, hauteur) relative à l'image entière, bornée à [0, 1]. */
        double[] zoneRelative() {
            javafx.scene.media.Media media = lecteur.getMedia();
            double x = Math.max(0, zone.getMinX() / media.getWidth());
            double y = Math.max(0, zone.getMinY() / media.getHeight());
            return new double[] {x, y, Math.min(1 - x, zone.getWidth() / media.getWidth()),
                    Math.min(1 - y, zone.getHeight() / media.getHeight())};
        }

        /** Les annotations sont dessinées en pixels vidéo, puis recadrées comme l'image. */
        void redessiner(long t) {
            javafx.scene.media.Media media = lecteur.getMedia();
            GraphicsContext g = dessin.getGraphicsContext2D();
            g.clearRect(0, 0, dessin.getWidth(), dessin.getHeight());
            g.save();
            g.scale(dessin.getWidth() / zone.getWidth(), dessin.getHeight() / zone.getHeight());
            g.translate(-zone.getMinX(), -zone.getMinY());
            CalqueAnnotations.dessiner(g, media.getWidth(), media.getHeight(), annotations, t, calque.getMode(),
                    editionActive ? selection : null, edition, false);
            g.restore();
        }
    }

    // ================================================================ frise et utilitaires

    /** Repères des images clés de l'annotation sélectionnée, et position actuelle. */
    private void dessinerFrise(long t) {
        GraphicsContext g = frise.getGraphicsContext2D();
        double w = frise.getWidth();
        double h = frise.getHeight();
        g.clearRect(0, 0, w, h);
        double duree = lecteur == null ? 0 : lecteur.getMedia().getDuration().toMillis();
        if (!(duree > 0)) {
            return;
        }
        g.setFill(Color.web("#e5e5ea"));
        g.fillRoundRect(0, h / 2 - 2, w, 4, 4, 4);
        if (selection != null) {
            g.setFill(Color.web(selection.getCouleur()));
            for (ImageCle ic : selection.getImagesCles()) {
                double x = ic.getTempsMs() / duree * w;
                g.fillPolygon(new double[] {x - 5, x, x + 5, x}, new double[] {h / 2, 2, h / 2, h - 2}, 4);
            }
        }
        g.setFill(Color.web("#4a4a4a"));
        for (Marqueur m : marqueurs) {
            double x = m.getTempsMs() / duree * w;
            g.fillRect(x - 1.5, h / 2 + 3, 3, h / 2 - 3);
        }
        double xc = t / duree * w;
        g.setStroke(Color.web("#1c1c1e"));
        g.setLineWidth(2);
        g.strokeLine(xc, 0, xc, h);
    }

    private void afficherEtat(String texte) {
        labelEtat.setText(texte);
    }

    private static String versHex(Color c) {
        return String.format(Locale.ROOT, "#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255), (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255));
    }

    private static String formater(long ms) {
        return String.format(Locale.ROOT, "%02d:%02d.%03d", ms / 60000, (ms / 1000) % 60, ms % 1000);
    }
}
