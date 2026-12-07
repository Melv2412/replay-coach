package ci.esatic.projet2.persistence.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import ci.esatic.projet2.core.modele.Section;
import ci.esatic.projet2.persistence.BaseDeDonnees;

/** Accès à la table section. */
public class SectionDao {

    private final BaseDeDonnees base;

    public SectionDao(BaseDeDonnees base) {
        this.base = base;
    }

    public Section inserer(Section section, long projetId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO section (projet_id, ordre, titre, contenu_html) VALUES (?, ?, ?, ?)",
                    Jdbc.optionsInsertion())) {
                ps.setLong(1, projetId);
                ps.setInt(2, section.getOrdre());
                ps.setString(3, section.getTitre());
                ps.setString(4, section.getContenuHtml());
                section.setId(Jdbc.idGenere(ps));
                section.setProjetId(projetId);
                return section;
            }
        });
    }

    public void mettreAJour(Section section) {
        Jdbc.exigerId(section.getId(), "La section");
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE section SET ordre = ?, titre = ?, contenu_html = ? WHERE id = ?")) {
                ps.setInt(1, section.getOrdre());
                ps.setString(2, section.getTitre());
                ps.setString(3, section.getContenuHtml());
                ps.setLong(4, section.getId());
                Jdbc.exigerUneLigne(ps.executeUpdate(), "Section", section.getId());
                return null;
            }
        });
    }

    public boolean supprimer(long id) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM section WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() == 1;
            }
        });
    }

    public List<Section> listerParProjet(long projetId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT * FROM section WHERE projet_id = ? ORDER BY ordre, id")) {
                ps.setLong(1, projetId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Section> sections = new ArrayList<>();
                    while (rs.next()) {
                        Section s = new Section(rs.getString("titre"), rs.getString("contenu_html"));
                        s.setId(rs.getLong("id"));
                        s.setProjetId(rs.getLong("projet_id"));
                        s.setOrdre(rs.getInt("ordre"));
                        sections.add(s);
                    }
                    return sections;
                }
            }
        });
    }
}
