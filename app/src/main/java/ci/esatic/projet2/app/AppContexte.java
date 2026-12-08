package ci.esatic.projet2.app;

import java.nio.file.Path;

import ci.esatic.projet2.iotclient.ClientIot;
import ci.esatic.projet2.persistence.BaseDeDonnees;
import ci.esatic.projet2.persistence.ProjetDepot;
import ci.esatic.projet2.persistence.json.ImportExportJson;
import javafx.scene.control.Alert;

/** Objets partagés par tous les écrans : base, dépôt, tâches d'arrière-plan. */
public final class AppContexte implements AutoCloseable {

    public static final Path FICHIER_BASE = Path.of(System.getProperty("user.home"), ".projet2", "projet2.db");

    private final BaseDeDonnees base;
    private final ProjetDepot depot;
    private final ImportExportJson json = new ImportExportJson();
    private final Taches taches = new Taches(AppContexte::afficherErreur);
    private final ClientIot iot = ClientIot.parDefaut();

    public AppContexte() {
        this.base = BaseDeDonnees.ouvrir(FICHIER_BASE);
        this.depot = new ProjetDepot(base);
    }

    public BaseDeDonnees base() { return base; }
    public ProjetDepot depot() { return depot; }
    public ImportExportJson json() { return json; }
    public Taches taches() { return taches; }
    /** Client du service IoT (optionnel : il peut ne pas être lancé). */
    public ClientIot iot() { return iot; }

    /** Affiche une erreur à l'utilisateur sans faire planter l'application (exigence BNF-04). */
    public static void afficherErreur(Throwable e) {
        Alert alerte = new Alert(Alert.AlertType.ERROR, e.getMessage() == null ? e.toString() : e.getMessage());
        alerte.setHeaderText("Une opération a échoué");
        alerte.show();
    }

    @Override
    public void close() {
        taches.close();
        base.close();
    }
}
