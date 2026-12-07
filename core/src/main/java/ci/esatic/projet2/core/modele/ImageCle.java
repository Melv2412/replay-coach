package ci.esatic.projet2.core.modele;

import java.util.ArrayList;
import java.util.List;

/**
 * Image clé d'une annotation : position des points de contrôle à un instant donné de la vidéo.
 * Entre deux images clés, les positions sont interpolées (étape 7).
 */
public class ImageCle {

    private Long id;
    private Long annotationId;
    private long tempsMs;
    private List<Point> points = new ArrayList<>();

    public ImageCle() {
    }

    public ImageCle(long tempsMs, List<Point> points) {
        setTempsMs(tempsMs);
        setPoints(points);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAnnotationId() { return annotationId; }
    public void setAnnotationId(Long annotationId) { this.annotationId = annotationId; }

    public long getTempsMs() { return tempsMs; }
    public final void setTempsMs(long tempsMs) {
        if (tempsMs < 0) {
            throw new IllegalArgumentException("Le temps d'une image clé ne peut pas être négatif : " + tempsMs);
        }
        this.tempsMs = tempsMs;
    }

    public List<Point> getPoints() { return points; }
    public final void setPoints(List<Point> points) {
        this.points = new ArrayList<>(points == null ? List.of() : points);
    }
}
