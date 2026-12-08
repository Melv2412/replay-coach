package ci.esatic.projet2.persistence.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

import ci.esatic.projet2.core.modele.LienCapteur;
import ci.esatic.projet2.persistence.BaseDeDonnees;

/** Accès à la table lien_capteur (une session capteur au plus par vidéo). */
public class LienCapteurDao {

    private final BaseDeDonnees base;

    public LienCapteurDao(BaseDeDonnees base) {
        this.base = base;
    }

    public Optional<LienCapteur> trouver(long mediaId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM lien_capteur WHERE media_id = ?")) {
                ps.setLong(1, mediaId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next()
                            ? Optional.of(new LienCapteur(mediaId, rs.getLong("session_id"), rs.getLong("decalage_ms")))
                            : Optional.empty();
                }
            }
        });
    }

    /** Crée le lien ou remplace celui qui existe pour cette vidéo. */
    public void enregistrer(LienCapteur lien) {
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT OR REPLACE INTO lien_capteur (media_id, session_id, decalage_ms) VALUES (?, ?, ?)")) {
                ps.setLong(1, lien.mediaId());
                ps.setLong(2, lien.sessionId());
                ps.setLong(3, lien.decalageMs());
                ps.executeUpdate();
                return null;
            }
        });
    }

    public boolean supprimer(long mediaId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM lien_capteur WHERE media_id = ?")) {
                ps.setLong(1, mediaId);
                return ps.executeUpdate() == 1;
            }
        });
    }
}
