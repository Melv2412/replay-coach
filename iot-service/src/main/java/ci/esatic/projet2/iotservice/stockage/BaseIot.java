package ci.esatic.projet2.iotservice.stockage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur.Mesure;

/**
 * Base SQLite PROPRE au service IoT (docs/CAHIER_DES_CHARGES.md §9.2) : un microservice possède ses données.
 * Toutes les méthodes sont synchronisées : une seule connexion, utilisée par un thread à la fois.
 */
public final class BaseIot implements AutoCloseable {

    /** Résumé d'une session pour la liste. */
    public record Session(long id, String debut, String fin, Double frequenceHz, Long tFlashMs,
            int nbMesures, long dureeMs) {
    }

    /** Événement ponctuel enregistré pendant une session. */
    public record Evenement(long tMs, String type) {
    }

    private static final String[] SCHEMA = {
        """
        CREATE TABLE IF NOT EXISTS session (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            debut TEXT NOT NULL,
            fin TEXT,
            frequence_hz REAL,
            t_flash_ms INTEGER
        )""",
        """
        CREATE TABLE IF NOT EXISTS mesure (
            session_id INTEGER NOT NULL REFERENCES session(id) ON DELETE CASCADE,
            t_ms INTEGER NOT NULL,
            ax REAL NOT NULL, ay REAL NOT NULL, az REAL NOT NULL,
            gx REAL NOT NULL, gy REAL NOT NULL, gz REAL NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS evenement (
            session_id INTEGER NOT NULL REFERENCES session(id) ON DELETE CASCADE,
            t_ms INTEGER NOT NULL,
            type TEXT NOT NULL CHECK (type IN ('BOUTON', 'FLASH'))
        )""",
        "CREATE INDEX IF NOT EXISTS idx_mesure_session ON mesure(session_id, t_ms)",
        "CREATE INDEX IF NOT EXISTS idx_evenement_session ON evenement(session_id, t_ms)"
    };

    private final Connection c;

    private BaseIot(String url) {
        try {
            c = DriverManager.getConnection(url);
            try (Statement st = c.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                for (String requete : SCHEMA) {
                    st.execute(requete);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Base du service IoT impossible à ouvrir : " + url, e);
        }
    }

    public static BaseIot ouvrir(Path fichier) {
        try {
            Path dossier = fichier.toAbsolutePath().getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Dossier de la base impossible à créer : " + fichier, e);
        }
        return new BaseIot("jdbc:sqlite:" + fichier.toAbsolutePath());
    }

    public static BaseIot enMemoire() {
        return new BaseIot("jdbc:sqlite::memory:");
    }

    public synchronized long creerSession(Instant debut) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO session (debut) VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, debut.toString());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public synchronized void terminerSession(long id, Instant fin) throws SQLException {
        long[] etendue = etendue(id);
        int nb = nombreMesures(id);
        Double frequence = nb > 1 && etendue[1] > etendue[0] ? (nb - 1) * 1000.0 / (etendue[1] - etendue[0]) : null;
        try (PreparedStatement ps = c.prepareStatement("UPDATE session SET fin = ?, frequence_hz = ? WHERE id = ?")) {
            ps.setString(1, fin.toString());
            if (frequence == null) {
                ps.setNull(2, Types.REAL);
            } else {
                ps.setDouble(2, Math.round(frequence * 10) / 10.0);
            }
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    /**
     * Clôture les sessions restées « en cours » après un arrêt brutal du service (coupure de courant,
     * fenêtre fermée de force). Leurs mesures déjà écrites sont conservées.
     *
     * @return le nombre de sessions clôturées
     */
    public synchronized int cloturerSessionsOrphelines() throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM session WHERE fin IS NULL")) {
            while (rs.next()) {
                ids.add(rs.getLong(1));
            }
        }
        for (long id : ids) {
            terminerSession(id, Instant.now());
        }
        return ids.size();
    }

    /** Mémorise le premier flash de la session (le recalage se fait sur lui). */
    public synchronized void definirFlashSiAbsent(long id, long tMs) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE session SET t_flash_ms = ? WHERE id = ? AND t_flash_ms IS NULL")) {
            ps.setLong(1, tMs);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** Insère un lot de mesures en une transaction (beaucoup plus rapide qu'une par une). */
    public synchronized void insererMesures(long sessionId, List<Mesure> lot) throws SQLException {
        if (lot.isEmpty()) {
            return;
        }
        c.setAutoCommit(false);
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO mesure (session_id, t_ms, ax, ay, az, gx, gy, gz) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            for (Mesure m : lot) {
                ps.setLong(1, sessionId);
                ps.setLong(2, m.tMs());
                ps.setDouble(3, m.ax());
                ps.setDouble(4, m.ay());
                ps.setDouble(5, m.az());
                ps.setDouble(6, m.gx());
                ps.setDouble(7, m.gy());
                ps.setDouble(8, m.gz());
                ps.addBatch();
            }
            ps.executeBatch();
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    public synchronized void insererEvenement(long sessionId, long tMs, String type) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO evenement (session_id, t_ms, type) VALUES (?, ?, ?)")) {
            ps.setLong(1, sessionId);
            ps.setLong(2, tMs);
            ps.setString(3, type);
            ps.executeUpdate();
        }
    }

    public synchronized List<Session> listerSessions() throws SQLException {
        List<Session> sessions = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT s.*, COUNT(m.t_ms) AS nb, MIN(m.t_ms) AS t_min, MAX(m.t_ms) AS t_max
                FROM session s LEFT JOIN mesure m ON m.session_id = s.id
                GROUP BY s.id ORDER BY s.id DESC""");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sessions.add(lireSession(rs));
            }
        }
        return sessions;
    }

    public synchronized Optional<Session> trouverSession(long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT s.*, COUNT(m.t_ms) AS nb, MIN(m.t_ms) AS t_min, MAX(m.t_ms) AS t_max
                FROM session s LEFT JOIN mesure m ON m.session_id = s.id
                WHERE s.id = ? GROUP BY s.id""")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lireSession(rs)) : Optional.empty();
            }
        }
    }

    public synchronized List<Mesure> mesures(long sessionId) throws SQLException {
        List<Mesure> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM mesure WHERE session_id = ? ORDER BY t_ms")) {
            ps.setLong(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Mesure(rs.getLong("t_ms"), rs.getDouble("ax"), rs.getDouble("ay"),
                            rs.getDouble("az"), rs.getDouble("gx"), rs.getDouble("gy"), rs.getDouble("gz")));
                }
            }
        }
        return liste;
    }

    public synchronized List<Evenement> evenements(long sessionId) throws SQLException {
        List<Evenement> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT t_ms, type FROM evenement WHERE session_id = ? ORDER BY t_ms")) {
            ps.setLong(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Evenement(rs.getLong("t_ms"), rs.getString("type")));
                }
            }
        }
        return liste;
    }

    private int nombreMesures(long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM mesure WHERE session_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private long[] etendue(long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT MIN(t_ms), MAX(t_ms) FROM mesure WHERE session_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new long[] {rs.getLong(1), rs.getLong(2)};
            }
        }
    }

    private static Session lireSession(ResultSet rs) throws SQLException {
        double f = rs.getDouble("frequence_hz");
        Double frequence = rs.wasNull() ? null : f;
        long flash = rs.getLong("t_flash_ms");
        Long tFlash = rs.wasNull() ? null : flash;
        int nb = rs.getInt("nb");
        long duree = nb > 1 ? rs.getLong("t_max") - rs.getLong("t_min") : 0;
        return new Session(rs.getLong("id"), rs.getString("debut"), rs.getString("fin"), frequence, tFlash, nb, duree);
    }

    @Override
    public synchronized void close() {
        try {
            c.close();
        } catch (SQLException e) {
            // fermeture : rien d'autre à faire
        }
    }
}
