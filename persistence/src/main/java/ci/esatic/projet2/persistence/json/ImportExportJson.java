package ci.esatic.projet2.persistence.json;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.persistence.PersistenceException;
import ci.esatic.projet2.persistence.ProjetDepot;

/**
 * Export d'un projet complet dans un fichier JSON lisible, et import dans la base.
 * Sert à échanger un module entre deux PC ou à faire une sauvegarde.
 *
 * Attention : les médias sont référencés par leur chemin. Sur un autre PC,
 * il faut copier les fichiers médias aux mêmes emplacements.
 */
public final class ImportExportJson {

    /** Version du format, pour pouvoir le faire évoluer plus tard. */
    public static final int VERSION_FORMAT = 1;

    /** Enveloppe du fichier exporté. */
    public static class Fichier {
        public int version = VERSION_FORMAT;
        public String application = "Projet 2 - Entraînement sportif";
        public Projet projet;
    }

    private final ObjectMapper json;

    public ImportExportJson() {
        SimpleModule dates = new SimpleModule("dates-iso");
        dates.addSerializer(Instant.class, new JsonSerializer<>() {
            @Override
            public void serialize(Instant v, JsonGenerator g, SerializerProvider p) throws IOException {
                g.writeString(v.toString());
            }
        });
        dates.addDeserializer(Instant.class, new JsonDeserializer<>() {
            @Override
            public Instant deserialize(JsonParser p, DeserializationContext c) throws IOException {
                return Instant.parse(p.getValueAsString());
            }
        });
        this.json = new ObjectMapper()
                .registerModule(dates)
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    public void exporter(Projet projet, Path fichier) {
        Fichier contenu = new Fichier();
        contenu.projet = projet;
        try {
            Path dossier = fichier.toAbsolutePath().getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
            json.writeValue(fichier.toFile(), contenu);
        } catch (IOException e) {
            throw new PersistenceException("Export JSON impossible : " + fichier, e);
        }
    }

    /** Lit un fichier exporté, sans toucher à la base. */
    public Projet lire(Path fichier) {
        try {
            Fichier contenu = json.readValue(fichier.toFile(), Fichier.class);
            if (contenu.projet == null) {
                throw new IOException("Le fichier ne contient pas de projet");
            }
            if (contenu.version > VERSION_FORMAT) {
                throw new IOException("Format trop récent (version " + contenu.version + ")");
            }
            return contenu.projet;
        } catch (IOException | IllegalArgumentException e) {
            throw new PersistenceException("Import JSON impossible : " + fichier + " (" + e.getMessage() + ")", e);
        }
    }

    /** Lit un fichier exporté et l'ajoute à la base comme NOUVEAU projet (nouveaux identifiants). */
    public Projet importer(Path fichier, ProjetDepot depot) {
        Projet projet = lire(fichier);
        oublierIdentifiants(projet);
        return depot.enregistrerNouveau(projet);
    }

    private static void oublierIdentifiants(Projet projet) {
        projet.setId(null);
        for (Section s : projet.getSections()) {
            s.setId(null);
            s.setProjetId(null);
            for (Media m : s.getMedias()) {
                m.setId(null);
                m.setSectionId(null);
                for (Annotation a : m.getAnnotations()) {
                    a.setId(null);
                    a.setMediaId(null);
                    for (ImageCle ic : a.getImagesCles()) {
                        ic.setId(null);
                        ic.setAnnotationId(null);
                    }
                }
                for (Marqueur mq : m.getMarqueurs()) {
                    mq.setId(null);
                    mq.setMediaId(null);
                }
            }
        }
    }
}
