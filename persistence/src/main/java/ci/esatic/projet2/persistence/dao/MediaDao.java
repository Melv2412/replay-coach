package ci.esatic.projet2.persistence.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.TypeMedia;
import ci.esatic.projet2.persistence.BaseDeDonnees;

/** Accès à la table media. */
public class MediaDao {

    private final BaseDeDonnees base;

    public MediaDao(BaseDeDonnees base) {
        this.base = base;
    }

    public Media inserer(Media media, long sectionId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO media (section_id, ordre, type, chemin, duree_ms) VALUES (?, ?, ?, ?, ?)",
                    Jdbc.optionsInsertion())) {
                ps.setLong(1, sectionId);
                ps.setInt(2, media.getOrdre());
                ps.setString(3, media.getType().name());
                ps.setString(4, media.getChemin());
                Jdbc.setLongOuNull(ps, 5, media.getDureeMs());
                media.setId(Jdbc.idGenere(ps));
                media.setSectionId(sectionId);
                return media;
            }
        });
    }

    public void mettreAJour(Media media) {
        Jdbc.exigerId(media.getId(), "Le média");
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE media SET ordre = ?, type = ?, chemin = ?, duree_ms = ? WHERE id = ?")) {
                ps.setInt(1, media.getOrdre());
                ps.setString(2, media.getType().name());
                ps.setString(3, media.getChemin());
                Jdbc.setLongOuNull(ps, 4, media.getDureeMs());
                ps.setLong(5, media.getId());
                Jdbc.exigerUneLigne(ps.executeUpdate(), "Média", media.getId());
                return null;
            }
        });
    }

    public boolean supprimer(long id) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM media WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() == 1;
            }
        });
    }

    public List<Media> listerParSection(long sectionId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT * FROM media WHERE section_id = ? ORDER BY ordre, id")) {
                ps.setLong(1, sectionId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Media> medias = new ArrayList<>();
                    while (rs.next()) {
                        Media m = new Media(TypeMedia.valueOf(rs.getString("type")), rs.getString("chemin"));
                        m.setId(rs.getLong("id"));
                        m.setSectionId(rs.getLong("section_id"));
                        m.setOrdre(rs.getInt("ordre"));
                        m.setDureeMs(Jdbc.getLongOuNull(rs, "duree_ms"));
                        medias.add(m);
                    }
                    return medias;
                }
            }
        });
    }
}
