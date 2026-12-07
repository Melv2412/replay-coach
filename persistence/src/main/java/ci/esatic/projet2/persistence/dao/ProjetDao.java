package ci.esatic.projet2.persistence.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ci.esatic.projet2.core.modele.Projet;
import ci.esatic.projet2.persistence.BaseDeDonnees;

/** Accès à la table projet (sans les enfants : voir ProjetDepot pour le chargement complet). */
public class ProjetDao {

    private final BaseDeDonnees base;

    public ProjetDao(BaseDeDonnees base) {
        this.base = base;
    }

    public Projet inserer(Projet projet) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO projet (nom, sport, description, cree_le, modifie_le) VALUES (?, ?, ?, ?, ?)",
                    Jdbc.optionsInsertion())) {
                ps.setString(1, projet.getNom());
                ps.setString(2, projet.getSport());
                ps.setString(3, projet.getDescription());
                ps.setString(4, projet.getCreeLe().toString());
                ps.setString(5, projet.getModifieLe().toString());
                projet.setId(Jdbc.idGenere(ps));
                return projet;
            }
        });
    }

    /** Met à jour nom, sport et description ; la date de modification passe à maintenant. */
    public void mettreAJour(Projet projet) {
        Jdbc.exigerId(projet.getId(), "Le projet");
        base.transaction(c -> {
            projet.setModifieLe(Instant.now());
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE projet SET nom = ?, sport = ?, description = ?, modifie_le = ? WHERE id = ?")) {
                ps.setString(1, projet.getNom());
                ps.setString(2, projet.getSport());
                ps.setString(3, projet.getDescription());
                ps.setString(4, projet.getModifieLe().toString());
                ps.setLong(5, projet.getId());
                Jdbc.exigerUneLigne(ps.executeUpdate(), "Projet", projet.getId());
                return null;
            }
        });
    }

    /** Signale une modification du projet (après un changement dans une section, un média…). */
    public void toucher(long projetId) {
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE projet SET modifie_le = ? WHERE id = ?")) {
                ps.setString(1, Instant.now().toString());
                ps.setLong(2, projetId);
                ps.executeUpdate();
                return null;
            }
        });
    }

    /** Signale une modification du projet qui contient ce média. */
    public void toucherParMedia(long mediaId) {
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE projet SET modifie_le = ? WHERE id = "
                    + "(SELECT s.projet_id FROM section s JOIN media m ON m.section_id = s.id WHERE m.id = ?)")) {
                ps.setString(1, Instant.now().toString());
                ps.setLong(2, mediaId);
                ps.executeUpdate();
                return null;
            }
        });
    }

    /** Supprime le projet et, par cascade, tout son contenu. */
    public boolean supprimer(long id) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM projet WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() == 1;
            }
        });
    }

    public Optional<Projet> trouverParId(long id) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM projet WHERE id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
                }
            }
        });
    }

    /** Tous les projets, le plus récemment modifié en premier. */
    public List<Projet> listerTous() {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM projet ORDER BY modifie_le DESC, id DESC");
                 ResultSet rs = ps.executeQuery()) {
                List<Projet> projets = new ArrayList<>();
                while (rs.next()) {
                    projets.add(lire(rs));
                }
                return projets;
            }
        });
    }

    private static Projet lire(ResultSet rs) throws SQLException {
        Projet p = new Projet(rs.getString("nom"), rs.getString("sport"), rs.getString("description"));
        p.setId(rs.getLong("id"));
        p.setCreeLe(Instant.parse(rs.getString("cree_le")));
        p.setModifieLe(Instant.parse(rs.getString("modifie_le")));
        return p;
    }
}
