package ci.esatic.projet2.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.persistence.json.ImportExportJson;

class ImportExportJsonTest {

    @TempDir
    Path dossier;

    @Test
    void exporterPuisImporterDonneUnProjetIdentiqueAvecDeNouveauxIds() throws Exception {
        try (BaseDeDonnees base = BaseDeDonnees.enMemoire()) {
            ProjetDepot depot = new ProjetDepot(base);
            Projet original = depot.enregistrerNouveau(ProjetDepotTest.exemple());
            Path fichier = dossier.resolve("tir.json");

            ImportExportJson io = new ImportExportJson();
            io.exporter(depot.chargerComplet(original.getId()).orElseThrow(), fichier);
            assertTrue(Files.readString(fichier).contains("\"version\" : 1"));

            Projet importe = io.importer(fichier, depot);
            assertNotEquals(original.getId(), importe.getId());
            assertEquals(2, depot.listerProjets().size());

            Projet relu = depot.chargerComplet(importe.getId()).orElseThrow();
            assertEquals(original.getNom(), relu.getNom());
            assertEquals(original.getCreeLe(), relu.getCreeLe());
            var video = relu.getSections().get(0).getMedias().get(0);
            assertEquals(2, video.getAnnotations().get(0).getImagesCles().size());
            assertEquals(2, video.getMarqueurs().size());
        }
    }

    @Test
    void unFichierInvalideDonneUneErreurClaire() throws Exception {
        Path fichier = dossier.resolve("abime.json");
        Files.writeString(fichier, "{ pas du json");
        assertThrows(PersistenceException.class, () -> new ImportExportJson().lire(fichier));
    }
}
