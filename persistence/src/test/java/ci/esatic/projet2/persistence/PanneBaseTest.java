package ci.esatic.projet2.persistence;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests de panne de la base de l'application : fichier abîmé au démarrage. */
class PanneBaseTest {

    @TempDir
    Path dossier;

    @Test
    void b1_fichierAbimeDonneUneErreurClaire() throws Exception {
        Path fichier = dossier.resolve("projet2.db");
        Files.writeString(fichier, "ceci n'est pas une base SQLite ".repeat(200));
        PersistenceException e = assertThrows(PersistenceException.class, () -> BaseDeDonnees.ouvrir(fichier));
        assertTrue(e.getMessage().contains("illisible"), e.getMessage());
    }

    @Test
    void b2_baseAbimeeMiseDeCoteSansPerteEtRedemarrage() throws Exception {
        Path fichier = dossier.resolve("projet2.db");
        String contenu = "données abîmées ".repeat(200);
        Files.writeString(fichier, contenu);
        assertThrows(PersistenceException.class, () -> BaseDeDonnees.ouvrir(fichier));

        // Le fichier a été relâché : on peut le renommer (sous Windows, impossible s'il restait ouvert).
        Path ancien = BaseDeDonnees.mettreDeCote(fichier);
        assertFalse(Files.exists(fichier));
        assertTrue(ancien.getFileName().toString().startsWith("projet2-illisible-"), ancien.toString());
        assertTrue(Files.readString(ancien).equals(contenu), "l'ancien fichier doit être conservé intact");

        try (BaseDeDonnees neuve = BaseDeDonnees.ouvrir(fichier)) {
            assertTrue(new ProjetDepot(neuve).projets().listerTous().isEmpty());
        }
    }
}
