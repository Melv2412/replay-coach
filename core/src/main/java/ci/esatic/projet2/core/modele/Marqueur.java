package ci.esatic.projet2.core.modele;

/** Repère dans une vidéo (« Préparation », « Lâcher »…), posé à la main ou par le bouton du capteur. */
public class Marqueur {

    private Long id;
    private Long mediaId;
    private long tempsMs;
    private String libelle;
    private SourceMarqueur source = SourceMarqueur.MANUEL;

    public Marqueur() {
    }

    public Marqueur(long tempsMs, String libelle, SourceMarqueur source) {
        setTempsMs(tempsMs);
        setLibelle(libelle);
        setSource(source);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMediaId() { return mediaId; }
    public void setMediaId(Long mediaId) { this.mediaId = mediaId; }

    public long getTempsMs() { return tempsMs; }
    public final void setTempsMs(long tempsMs) {
        if (tempsMs < 0) {
            throw new IllegalArgumentException("Le temps d'un marqueur ne peut pas être négatif : " + tempsMs);
        }
        this.tempsMs = tempsMs;
    }

    public String getLibelle() { return libelle; }
    public final void setLibelle(String libelle) {
        this.libelle = libelle == null ? "" : libelle.trim();
    }

    public SourceMarqueur getSource() { return source; }
    public final void setSource(SourceMarqueur source) {
        this.source = source == null ? SourceMarqueur.MANUEL : source;
    }
}
