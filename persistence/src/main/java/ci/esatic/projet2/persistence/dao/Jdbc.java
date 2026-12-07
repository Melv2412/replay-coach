package ci.esatic.projet2.persistence.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/** Petites aides JDBC partagées par les DAO. */
final class Jdbc {

    private Jdbc() {
    }

    /** Exécute un INSERT préparé avec RETURN_GENERATED_KEYS et renvoie l'id créé. */
    static long idGenere(PreparedStatement ps) throws SQLException {
        ps.executeUpdate();
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (!rs.next()) {
                throw new SQLException("Aucun identifiant généré");
            }
            return rs.getLong(1);
        }
    }

    static int optionsInsertion() {
        return Statement.RETURN_GENERATED_KEYS;
    }

    static void setLongOuNull(PreparedStatement ps, int index, Long valeur) throws SQLException {
        if (valeur == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setLong(index, valeur);
        }
    }

    static Long getLongOuNull(ResultSet rs, String colonne) throws SQLException {
        long v = rs.getLong(colonne);
        return rs.wasNull() ? null : v;
    }

    static void exigerId(Long id, String quoi) {
        if (id == null) {
            throw new IllegalArgumentException(quoi + " n'a pas d'identifiant : il faut d'abord l'insérer.");
        }
    }

    static void exigerUneLigne(int lignes, String quoi, long id) throws SQLException {
        if (lignes != 1) {
            throw new SQLException(quoi + " introuvable : id " + id);
        }
    }
}
