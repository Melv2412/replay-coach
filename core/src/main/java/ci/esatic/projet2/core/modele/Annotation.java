package ci.esatic.projet2.core.modele;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Annotation posée sur un média (point ou courbe), visible entre debutMs et finMs.
 * Sur une image fixe : une seule image clé, à t = 0.
 * Sur une vidéo : plusieurs images clés, triées par temps.
 */
public class Annotation {

    private Long id;
    private Long mediaId;
    private TypeAnnotation type = TypeAnnotation.COURBE;
    private String couleur = "#FF3B30";
    private double epaisseur = 3.0;
    private long debutMs;
    private long finMs;
    private List<ImageCle> imagesCles = new ArrayList<>();

    public Annotation() {
    }

    public Annotation(TypeAnnotation type, String couleur, double epaisseur, long debutMs, long finMs) {
        setType(type);
        setCouleur(couleur);
        setEpaisseur(epaisseur);
        definirIntervalle(debutMs, finMs);
    }

    /** Vrai si l'annotation doit être affichée à l'instant t. */
    public boolean estVisibleA(long tMs) {
        return tMs >= debutMs && tMs <= finMs;
    }

    /** Ajoute une image clé, ou remplace celle qui existe déjà au même instant. Garde la liste triée. */
    public void ajouterImageCle(ImageCle imageCle) {
        imagesCles.removeIf(ic -> ic.getTempsMs() == imageCle.getTempsMs());
        imagesCles.add(imageCle);
        imagesCles.sort(Comparator.comparingLong(ImageCle::getTempsMs));
    }

    public final void definirIntervalle(long debut, long fin) {
        if (debut < 0 || fin < debut) {
            throw new IllegalArgumentException("Intervalle invalide : [" + debut + ", " + fin + "]");
        }
        this.debutMs = debut;
        this.finMs = fin;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMediaId() { return mediaId; }
    public void setMediaId(Long mediaId) { this.mediaId = mediaId; }

    public TypeAnnotation getType() { return type; }
    public final void setType(TypeAnnotation type) {
        if (type == null) {
            throw new IllegalArgumentException("Le type d'annotation est obligatoire.");
        }
        this.type = type;
    }

    public String getCouleur() { return couleur; }
    /** Couleur au format hexadécimal #RRGGBB. */
    public final void setCouleur(String couleur) {
        if (couleur == null || !couleur.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Couleur attendue au format #RRGGBB : " + couleur);
        }
        this.couleur = couleur.toUpperCase();
    }

    public double getEpaisseur() { return epaisseur; }
    public final void setEpaisseur(double epaisseur) {
        if (!(epaisseur > 0)) {
            throw new IllegalArgumentException("L'épaisseur doit être positive : " + epaisseur);
        }
        this.epaisseur = epaisseur;
    }

    public long getDebutMs() { return debutMs; }
    public void setDebutMs(long debutMs) { definirIntervalle(debutMs, Math.max(debutMs, finMs)); }

    public long getFinMs() { return finMs; }
    public void setFinMs(long finMs) { definirIntervalle(debutMs, finMs); }

    public List<ImageCle> getImagesCles() { return imagesCles; }
    public void setImagesCles(List<ImageCle> imagesCles) {
        this.imagesCles = new ArrayList<>();
        if (imagesCles != null) {
            imagesCles.forEach(this::ajouterImageCle);
        }
    }
}
