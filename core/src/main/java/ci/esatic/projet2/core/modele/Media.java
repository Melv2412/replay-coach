package ci.esatic.projet2.core.modele;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Fichier image, vidéo ou son d'une section.
 * La base ne stocke que le chemin : le fichier reste sur le disque.
 */
public class Media {

    private Long id;
    private Long sectionId;
    private int ordre;
    private TypeMedia type;
    private String chemin;
    private Long dureeMs;
    private List<Annotation> annotations = new ArrayList<>();
    private List<Marqueur> marqueurs = new ArrayList<>();

    public Media() {
    }

    public Media(TypeMedia type, String chemin) {
        setType(type);
        setChemin(chemin);
    }

    /** Ajoute un marqueur en gardant la liste triée par temps. */
    public void ajouterMarqueur(Marqueur marqueur) {
        marqueurs.add(marqueur);
        marqueurs.sort(Comparator.comparingLong(Marqueur::getTempsMs));
    }

    public void ajouterAnnotation(Annotation annotation) {
        annotations.add(annotation);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSectionId() { return sectionId; }
    public void setSectionId(Long sectionId) { this.sectionId = sectionId; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }

    public TypeMedia getType() { return type; }
    public final void setType(TypeMedia type) {
        if (type == null) {
            throw new IllegalArgumentException("Le type de média est obligatoire.");
        }
        this.type = type;
    }

    public String getChemin() { return chemin; }
    public final void setChemin(String chemin) {
        if (chemin == null || chemin.isBlank()) {
            throw new IllegalArgumentException("Le chemin du média est obligatoire.");
        }
        this.chemin = chemin;
    }

    /** Durée en ms pour une vidéo ou un son ; null pour une image ou si elle est inconnue. */
    public Long getDureeMs() { return dureeMs; }
    public void setDureeMs(Long dureeMs) { this.dureeMs = dureeMs; }

    public List<Annotation> getAnnotations() { return annotations; }
    public void setAnnotations(List<Annotation> annotations) {
        this.annotations = new ArrayList<>(annotations == null ? List.of() : annotations);
    }

    public List<Marqueur> getMarqueurs() { return marqueurs; }
    public void setMarqueurs(List<Marqueur> marqueurs) {
        this.marqueurs = new ArrayList<>();
        if (marqueurs != null) {
            marqueurs.forEach(this::ajouterMarqueur);
        }
    }
}
