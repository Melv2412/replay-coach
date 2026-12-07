package ci.esatic.projet2.core.modele;

import java.util.ArrayList;
import java.util.List;

/** Chapitre d'un module d'entraînement : un texte HTML et des médias. */
public class Section {

    private Long id;
    private Long projetId;
    private int ordre;
    private String titre;
    private String contenuHtml = "";
    private List<Media> medias = new ArrayList<>();

    public Section() {
    }

    public Section(String titre, String contenuHtml) {
        setTitre(titre);
        setContenuHtml(contenuHtml);
    }

    /** Ajoute un média à la fin de la section. */
    public void ajouterMedia(Media media) {
        media.setOrdre(medias.size());
        medias.add(media);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjetId() { return projetId; }
    public void setProjetId(Long projetId) { this.projetId = projetId; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }

    public String getTitre() { return titre; }
    public final void setTitre(String titre) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre de la section est obligatoire.");
        }
        this.titre = titre.trim();
    }

    public String getContenuHtml() { return contenuHtml; }
    public final void setContenuHtml(String contenuHtml) {
        this.contenuHtml = contenuHtml == null ? "" : contenuHtml;
    }

    public List<Media> getMedias() { return medias; }
    public void setMedias(List<Media> medias) {
        this.medias = new ArrayList<>(medias == null ? List.of() : medias);
    }
}
