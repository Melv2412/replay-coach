package ci.esatic.projet2.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Connexion à la base SQLite de l'application.
 *
 * - Crée le schéma à l'ouverture (schema.sql).
 * - Active les clés étrangères : supprimer un projet supprime ses sections, médias, annotations…
 * - Toutes les opérations passent par {@link #transaction(Travail)} : en cas d'erreur, rien n'est écrit.
 *
 * Une seule connexion est partagée ; les transactions sont sérialisées (synchronized).
 * Dans l'interface, appeler la base depuis un thread de travail, pas depuis le thread JavaFX.
 */
public final class BaseDeDonnees implements AutoCloseable {

    /** Travail exécuté dans une transaction. */
    @FunctionalInterface
    public interface Travail<T> {
        T executer(Connection connexion) throws SQLException;
    }

    private final Connection connexion;

    private BaseDeDonnees(String url) {
        try {
            this.connexion = DriverManager.getConnection(url);
        } catch (SQLException e) {
            throw new PersistenceException("Impossible d'ouvrir la base " + url, e);
        }
        try {
            try (Statement st = connexion.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
            creerSchema();
        } catch (SQLException e) {
            // Fichier abîmé ou qui n'est pas une base SQLite : on relâche le fichier
            // (sous Windows, il resterait verrouillé et ne pourrait pas être renommé).
            try {
                connexion.close();
            } catch (SQLException ignoree) {
                // rien de plus à faire
            }
            throw new PersistenceException("La base " + url.replace("jdbc:sqlite:", "")
                    + " est illisible (" + e.getMessage() + ")", e);
        }
    }

    /**
     * Met de côté une base illisible en la renommant (elle n'est jamais supprimée), pour pouvoir
     * repartir d'une base vide. Renvoie le nouveau nom du fichier.
     */
    public static Path mettreDeCote(Path fichier) {
        String horodatage = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String nom = fichier.getFileName().toString().replaceFirst("\\.db$", "");
        Path cible = fichier.resolveSibling(nom + "-illisible-" + horodatage + ".db");
        try {
            return Files.move(fichier, cible);
        } catch (IOException e) {
            throw new PersistenceException("Impossible de renommer " + fichier + " : " + e.getMessage(), e);
        }
    }

    /** Ouvre (ou crée) la base dans un fichier. */
    public static BaseDeDonnees ouvrir(Path fichier) {
        try {
            Path dossier = fichier.toAbsolutePath().getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
        } catch (IOException e) {
            throw new PersistenceException("Impossible de créer le dossier de la base : " + fichier, e);
        }
        return new BaseDeDonnees("jdbc:sqlite:" + fichier.toAbsolutePath());
    }

    /** Base temporaire en mémoire, utilisée par les tests. */
    public static BaseDeDonnees enMemoire() {
        return new BaseDeDonnees("jdbc:sqlite::memory:");
    }

    /**
     * Exécute un travail dans une transaction : tout est validé, ou tout est annulé.
     * Une transaction appelée à l'intérieur d'une autre fait partie de celle-ci.
     */
    public synchronized <T> T transaction(Travail<T> travail) {
        try {
            if (!connexion.getAutoCommit()) {
                return travail.executer(connexion); // déjà dans une transaction
            }
            connexion.setAutoCommit(false);
            try {
                T resultat = travail.executer(connexion);
                connexion.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            } finally {
                connexion.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Erreur SQL : " + e.getMessage(), e);
        }
    }

    private void creerSchema() throws SQLException {
        String script;
        try (InputStream in = BaseDeDonnees.class.getResourceAsStream("schema.sql")) {
            if (in == null) {
                throw new SQLException("schema.sql introuvable dans les ressources");
            }
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SQLException("Lecture de schema.sql impossible", e);
        }
        try (Statement st = connexion.createStatement()) {
            for (String requete : script.split(";")) {
                String sansCommentaires = requete.replaceAll("(?m)^\\s*--.*$", "").trim();
                if (!sansCommentaires.isEmpty()) {
                    st.execute(sansCommentaires);
                }
            }
        }
    }

    @Override
    public synchronized void close() {
        try {
            connexion.close();
        } catch (SQLException e) {
            throw new PersistenceException("Fermeture de la base impossible", e);
        }
    }
}
