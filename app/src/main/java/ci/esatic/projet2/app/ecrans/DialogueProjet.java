package ci.esatic.projet2.app.ecrans;

import java.util.Optional;

import ci.esatic.projet2.core.modele.Projet;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Fenêtre de création ou de modification d'un module (nom, sport, description). */
final class DialogueProjet {

    private DialogueProjet() {
    }

    /** @param existant projet à modifier, ou null pour en créer un nouveau */
    static Optional<Projet> afficher(Projet existant) {
        Dialog<Projet> dialogue = new Dialog<>();
        dialogue.setTitle(existant == null ? "Nouveau module" : "Modifier le module");
        dialogue.setHeaderText(existant == null ? "Nouveau module d'entraînement" : "Informations du module");

        ButtonType valider = new ButtonType(existant == null ? "Créer" : "Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialogue.getDialogPane().getButtonTypes().addAll(valider, ButtonType.CANCEL);

        TextField nom = new TextField(existant == null ? "" : existant.getNom());
        nom.setPromptText("Ex. : Tir en suspension");
        TextField sport = new TextField(existant == null ? "" : existant.getSport());
        sport.setPromptText("Ex. : Basket");
        TextArea description = new TextArea(existant == null ? "" : existant.getDescription());
        description.setPrefRowCount(3);
        description.setWrapText(true);

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(10);
        grille.setPadding(new Insets(10));
        grille.addRow(0, new Label("Nom"), nom);
        grille.addRow(1, new Label("Sport"), sport);
        grille.addRow(2, new Label("Description"), description);
        dialogue.getDialogPane().setContent(grille);

        dialogue.getDialogPane().lookupButton(valider).disableProperty()
                .bind(nom.textProperty().map(String::isBlank));
        Platform.runLater(nom::requestFocus);

        dialogue.setResultConverter(bouton -> {
            if (bouton != valider) {
                return null;
            }
            Projet p = existant == null ? new Projet(nom.getText(), sport.getText(), description.getText()) : existant;
            if (existant != null) {
                p.setNom(nom.getText());
                p.setSport(sport.getText());
                p.setDescription(description.getText());
            }
            return p;
        });
        return dialogue.showAndWait();
    }
}
