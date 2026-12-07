package ci.esatic.projet2.persistence.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ci.esatic.projet2.core.modele.Annotation;
import ci.esatic.projet2.core.modele.ImageCle;
import ci.esatic.projet2.core.modele.Point;
import ci.esatic.projet2.core.modele.TypeAnnotation;
import ci.esatic.projet2.persistence.BaseDeDonnees;

/**
 * Accès aux tables annotation et image_cle.
 * Une annotation est toujours lue et écrite AVEC ses images clés.
 * Les points d'une image clé sont stockés en JSON : [{"x":0.1,"y":0.2}, ...].
 */
public class AnnotationDao {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<List<Point>> LISTE_POINTS = new TypeReference<>() { };

    private final BaseDeDonnees base;

    public AnnotationDao(BaseDeDonnees base) {
        this.base = base;
    }

    public Annotation inserer(Annotation annotation, long mediaId) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO annotation (media_id, type, couleur, epaisseur, debut_ms, fin_ms) VALUES (?, ?, ?, ?, ?, ?)",
                    Jdbc.optionsInsertion())) {
                ps.setLong(1, mediaId);
                remplirChamps(ps, annotation, 2);
                annotation.setId(Jdbc.idGenere(ps));
                annotation.setMediaId(mediaId);
            }
            insererImagesCles(c, annotation);
            return annotation;
        });
    }

    /** Met à jour l'annotation et remplace toutes ses images clés. */
    public void mettreAJour(Annotation annotation) {
        Jdbc.exigerId(annotation.getId(), "L'annotation");
        base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE annotation SET type = ?, couleur = ?, epaisseur = ?, debut_ms = ?, fin_ms = ? WHERE id = ?")) {
                remplirChamps(ps, annotation, 1);
                ps.setLong(6, annotation.getId());
                Jdbc.exigerUneLigne(ps.executeUpdate(), "Annotation", annotation.getId());
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM image_cle WHERE annotation_id = ?")) {
                ps.setLong(1, annotation.getId());
                ps.executeUpdate();
            }
            insererImagesCles(c, annotation);
            return null;
        });
    }

    public boolean supprimer(long id) {
        return base.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM annotation WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() == 1;
            }
        });
    }

    public List<Annotation> listerParMedia(long mediaId) {
        return base.transaction(c -> {
            List<Annotation> annotations = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT * FROM annotation WHERE media_id = ? ORDER BY id")) {
                ps.setLong(1, mediaId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Annotation a = new Annotation(TypeAnnotation.valueOf(rs.getString("type")),
                                rs.getString("couleur"), rs.getDouble("epaisseur"),
                                rs.getLong("debut_ms"), rs.getLong("fin_ms"));
                        a.setId(rs.getLong("id"));
                        a.setMediaId(rs.getLong("media_id"));
                        annotations.add(a);
                    }
                }
            }
            for (Annotation a : annotations) {
                a.setImagesCles(lireImagesCles(c, a.getId()));
            }
            return annotations;
        });
    }

    // ---------------------------------------------------------------- interne

    private static void remplirChamps(PreparedStatement ps, Annotation a, int debut) throws SQLException {
        ps.setString(debut, a.getType().name());
        ps.setString(debut + 1, a.getCouleur());
        ps.setDouble(debut + 2, a.getEpaisseur());
        ps.setLong(debut + 3, a.getDebutMs());
        ps.setLong(debut + 4, a.getFinMs());
    }

    private static void insererImagesCles(Connection c, Annotation annotation) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO image_cle (annotation_id, temps_ms, points_json) VALUES (?, ?, ?)",
                Jdbc.optionsInsertion())) {
            for (ImageCle ic : annotation.getImagesCles()) {
                ps.setLong(1, annotation.getId());
                ps.setLong(2, ic.getTempsMs());
                ps.setString(3, versJson(ic.getPoints()));
                ic.setId(Jdbc.idGenere(ps));
                ic.setAnnotationId(annotation.getId());
            }
        }
    }

    private static List<ImageCle> lireImagesCles(Connection c, long annotationId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM image_cle WHERE annotation_id = ? ORDER BY temps_ms")) {
            ps.setLong(1, annotationId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ImageCle> liste = new ArrayList<>();
                while (rs.next()) {
                    ImageCle ic = new ImageCle(rs.getLong("temps_ms"), depuisJson(rs.getString("points_json")));
                    ic.setId(rs.getLong("id"));
                    ic.setAnnotationId(annotationId);
                    liste.add(ic);
                }
                return liste;
            }
        }
    }

    private static String versJson(List<Point> points) throws SQLException {
        try {
            return JSON.writeValueAsString(points);
        } catch (JsonProcessingException e) {
            throw new SQLException("Conversion des points en JSON impossible", e);
        }
    }

    private static List<Point> depuisJson(String json) throws SQLException {
        try {
            return JSON.readValue(json, LISTE_POINTS);
        } catch (JsonProcessingException e) {
            throw new SQLException("Points JSON illisibles : " + json, e);
        }
    }
}
