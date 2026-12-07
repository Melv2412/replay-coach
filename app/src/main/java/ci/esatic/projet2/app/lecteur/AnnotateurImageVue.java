package ci.esatic.projet2.app.lecteur;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ci.esatic.projet2.app.annotation.CalqueAnnotations;
import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.TypeAnnotation;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Annotation d'une IMAGE FIXE (étape intermédiaire du sujet) : points et courbes sur une photo.
 *
 * Une image n'a pas de temps : chaque annotation a une seule image clé, à t = 0.
 * Chaque modification à la souris met cette image clé à jour directement.
 */
public final class AnnotateurImageVue extends BorderPane implements EditeurAnnotations {

    private static final double LARGEUR = 800;
    private static final double HAUTEUR = 450;

    private final ImageView image = new ImageView();
    private final CalqueAnnotations calque = new CalqueAnnotations();
    private final ObservableList<Annotation> annotations = FXCollections.observableArrayList();
    private final List<Annotation> supprimees = new ArrayList<>();
    private final ListView<Annotation> liste = new ListView<>(annotations);
    private final ColorPicker choixCouleur = new ColorPicker(Color.web("#FF3B30"));
    private final Slider choixEpaisseur = new Slider(1, 12, 4);
    private final Label labelEtat = new Label();
    private final BooleanProperty modifie = new SimpleBooleanProperty(false);
    private final List<Point> edition = new ArrayList<>();
    private Annotation selection;
    private int poigneeDeplacee = -1;
    private boolean editionActive = true;
    private Node panneauEdition;

    public AnnotateurImageVue() {
        image.setFitWidth(LARGEUR);
        image.setFitHeight(HAUTEUR);
        image.setPreserveRatio(true);
        image.layoutBoundsProperty().addListener((obs, a, b) -> {
            calque.setWidth(b.getWidth());
            calque.setHeight(b.getHeight());
            redessiner();
        });
        StackPane superposition = new StackPane(image, calque);
        superposition.setMaxSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);
        StackPane cadre = new StackPane(superposition);
        cadre.setMinSize(LARGEUR, HAUTEUR);
        cadre.setPrefSize(LARGEUR, HAUTEUR);
        cadre.setStyle("-fx-background-color: #111111;");
        setCenter(cadre);

        labelEtat.setStyle("-fx-text-fill: #666666;");
        BorderPane.setMargin(labelEtat, new Insets(8, 0, 0, 0));
        setBottom(labelEtat);

        construirePanneau();
        brancherSouris();
        setPadding(new Insets(12));
        afficherEtat("Choisis « Nouvelle courbe » ou « Nouveaux points », puis clique sur l'image.");
    }

    // ================================================================ EditeurAnnotations

    @Override
    public Region vue() {
        return this;
    }

    @Override
    public void charger(File fichier, List<Annotation> existantes) {
        image.setImage(new Image(fichier.toURI().toString(), true));
        annotations.setAll(existantes);
        supprimees.clear();
        selectionner(null);
        modifie.set(false);
        redessiner();
    }

    @Override
    public List<Annotation> getAnnotations() {
        return List.copyOf(annotations);
    }

    @Override
    public List<Annotation> getAnnotationsSupprimees() {
        return List.copyOf(supprimees);
    }

    @Override
    public BooleanProperty modifieProperty() {
        return modifie;
    }

    @Override
    public void marquerEnregistre() {
        supprimees.clear();
        modifie.set(false);
        liste.refresh();
    }

    @Override
    public void setEditionActive(boolean active) {
        editionActive = active;
        setRight(active ? panneauEdition : null);
        labelEtat.setVisible(active);
        if (!active) {
            selectionner(null);
        }
    }

    // ================================================================ construction

    private void construirePanneau() {
        Button courbe = new Button("Nouvelle courbe");
        courbe.setOnAction(e -> creer(TypeAnnotation.COURBE));
        Button points = new Button("Nouveaux points");
        points.setOnAction(e -> creer(TypeAnnotation.POINT));
        Button supprimer = new Button("Supprimer l'annotation");
        supprimer.setOnAction(e -> supprimerSelection());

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

        liste.setPrefWidth(230);
        liste.setPrefHeight(200);
        liste.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Annotation a, boolean vide) {
                super.updateItem(a, vide);
                if (vide || a == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    int nbPoints = a.getImagesCles().isEmpty() ? 0 : a.getImagesCles().get(0).getPoints().size();
                    setText((a.getType() == TypeAnnotation.COURBE ? "Courbe " : "Points ")
                            + (annotations.indexOf(a) + 1) + "  ·  " + nbPoints + " point(s)");
                    setGraphic(new Circle(5, Color.web(a.getCouleur())));
                }
            }
        });
        liste.getSelectionModel().selectedItemProperty().addListener((obs, a, b) -> {
            if (b != selection) {
                selectionner(b);
            }
        });

        Label aide = new Label("Clic : ajouter un point\nGlisser : déplacer\nDouble-clic : retirer");
        aide.setStyle("-fx-text-fill: #666666;");

        VBox panneau = new VBox(8, titre("Annotations"), liste, new HBox(6, courbe, points), new Separator(),
                titre("Annotation sélectionnée"),
                new HBox(6, new Label("Couleur"), choixCouleur),
                new HBox(6, new Label("Épaisseur"), choixEpaisseur),
                supprimer, new Separator(), aide);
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

    private void brancherSouris() {
        calque.setOnMousePressed(e -> {
            if (!editionActive || selection == null || e.getButton() != MouseButton.PRIMARY) {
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
            appliquerEdition();
        });
        calque.setOnMouseDragged(e -> {
            if (poigneeDeplacee >= 0 && poigneeDeplacee < edition.size()) {
                edition.set(poigneeDeplacee, calque.versRelatif(e.getX(), e.getY()));
                appliquerEdition();
            }
        });
        calque.setOnMouseReleased(e -> poigneeDeplacee = -1);
    }

    // ================================================================ édition

    private void creer(TypeAnnotation type) {
        Annotation a = new Annotation(type, versHex(choixCouleur.getValue()), choixEpaisseur.getValue(), 0, 0);
        annotations.add(a);
        selectionner(a);
        liste.getSelectionModel().select(a);
        changement();
        afficherEtat("Clique sur l'image pour placer les points.");
    }

    private void selectionner(Annotation a) {
        selection = a;
        edition.clear();
        if (a != null) {
            if (!a.getImagesCles().isEmpty()) {
                edition.addAll(a.getImagesCles().get(0).getPoints());
            }
            choixCouleur.setValue(Color.web(a.getCouleur()));
            choixEpaisseur.setValue(a.getEpaisseur());
        } else {
            liste.getSelectionModel().clearSelection();
        }
        redessiner();
    }

    /** Recopie les points édités dans l'unique image clé (t = 0) de l'annotation. */
    private void appliquerEdition() {
        if (selection == null) {
            return;
        }
        selection.setImagesCles(edition.isEmpty() ? List.of() : List.of(new ImageCle(0, new ArrayList<>(edition))));
        changement();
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
        liste.refresh();
        redessiner();
    }

    private void redessiner() {
        calque.redessiner(annotations, 0, editionActive ? selection : null, edition);
    }

    private void afficherEtat(String texte) {
        labelEtat.setText(texte);
    }

    private static String versHex(Color c) {
        return String.format(Locale.ROOT, "#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255), (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255));
    }
}
