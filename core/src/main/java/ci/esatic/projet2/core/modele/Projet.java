package ci.esatic.projet2.core.modele;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Module d'entraînement (par exemple « Basket, tir en suspension »). */
public class Projet {

    private Long id;
    private String nom;
    private String sport = "";
    private String description = "";
    private Instant creeLe = Instant.now();
    private Instant modifieLe = creeLe;
    private List<Section> sections = new ArrayList<>();

    public Projet() {
    }

    public Projet(String nom, String sport, String description) {
        setNom(nom);
        setSport(sport);
        setDescription(description);
    }

    /** Ajoute une section à la fin du projet. */
    public void ajouterSection(Section section) {
        section.setOrdre(sections.size());
        sections.add(section);
    }

    /** Recalcule l'ordre des sections après un déplacement ou une suppression. */
    public void renumeroterSections() {
        for (int i = 0; i < sections.size(); i++) {
            sections.get(i).setOrdre(i);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public final void setNom(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire.");
        }
        this.nom = nom.trim();
    }

    public String getSport() { return sport; }
    public final void setSport(String sport) { this.sport = sport == null ? "" : sport.trim(); }

    public String getDescription() { return description; }
    public final void setDescription(String description) { this.description = description == null ? "" : description; }

    public Instant getCreeLe() { return creeLe; }
    public void setCreeLe(Instant creeLe) { this.creeLe = creeLe; }

    public Instant getModifieLe() { return modifieLe; }
    public void setModifieLe(Instant modifieLe) { this.modifieLe = modifieLe; }

    public List<Section> getSections() { return sections; }
    public void setSections(List<Section> sections) {
        this.sections = new ArrayList<>(sections == null ? List.of() : sections);
    }
}
