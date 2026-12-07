package ci.esatic.projet2.persistence.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.SourceMarqueur;
import ci.esatic.projet2.persistence.BaseDeDonnees;

/** Accès à la table marqueur. */
public class MarqueurDao {

    private final BaseDeDonnees base;

    public MarqueurDao(BaseDeDonnees base) {
        this.base = base;
    }

    public Marqueur inserer(Marqueur marqueur, long mediaId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO marqueur (media_id, temps_ms, libelle, source) VALUES (?, ?, ?, ?)",
                    Jdbc.optionsInsertion())) {
                ps.setLong(1, mediaId);
                ps.setLong(2, marqueur.getTempsMs());
                ps.setString(3, marqueur.getLibelle());
                ps.setString(4, marqueur.getSource().name());
                marqueur.setId(Jdbc.idGenere(ps));
                marqueur.setMediaId(mediaId);
                return marqueur;
            }
        });
    }

    public void mettreAJour(Marqueur marqueur) {
        Jdbc.exigerId(marqueur.getId(), "Le marqueur");
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE marqueur SET temps_ms = ?, libelle = ?, source = ? WHERE id = ?")) {
                ps.setLong(1, marqueur.getTempsMs());
                ps.setString(2, marqueur.getLibelle());
                ps.setString(3, marqueur.getSource().name());
                ps.setLong(4, marqueur.getId());
                Jdbc.exigerUneLigne(ps.executeUpdate(), "Marqueur", marqueur.getId());
                return null;
            }
        });
    }

    public boolean supprimer(long id) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM marqueur WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() == 1;
            }
        });
    }

    /** Marqueurs d'un média, triés par temps. */
    public List<Marqueur> listerParMedia(long mediaId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT * FROM marqueur WHERE media_id = ? ORDER BY temps_ms, id")) {
                ps.setLong(1, mediaId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Marqueur> marqueurs = new ArrayList<>();
                    while (rs.next()) {
                        Marqueur m = new Marqueur(rs.getLong("temps_ms"), rs.getString("libelle"),
                                SourceMarqueur.valueOf(rs.getString("source")));
                        m.setId(rs.getLong("id"));
                        m.setMediaId(mediaId);
                        marqueurs.add(m);
                    }
                    return marqueurs;
                }
            }
        });
    }
}
