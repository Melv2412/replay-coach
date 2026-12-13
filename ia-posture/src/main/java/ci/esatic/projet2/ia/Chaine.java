package ci.esatic.projet2.ia;

import java.util.List;

/**
 * Suite d'articulations reliées, transformée en courbe d'annotation (par exemple épaule → coude → poignet).
 * L'ordre compte : la spline passe par les points dans cet ordre.
 */
public enum Chaine {
    BRAS_DROIT("Bras droit", Articulation.EPAULE_DROITE, Articulation.COUDE_DROIT, Articulation.POIGNET_DROIT),
    BRAS_GAUCHE("Bras gauche", Articulation.EPAULE_GAUCHE, Articulation.COUDE_GAUCHE, Articulation.POIGNET_GAUCHE),
    JAMBE_DROITE("Jambe droite", Articulation.HANCHE_DROITE, Articulation.GENOU_DROIT, Articulation.CHEVILLE_DROITE),
    JAMBE_GAUCHE("Jambe gauche", Articulation.HANCHE_GAUCHE, Articulation.GENOU_GAUCHE, Articulation.CHEVILLE_GAUCHE),
    TRONC_ET_BRAS_DROIT("Tronc + bras droit", Articulation.HANCHE_DROITE, Articulation.EPAULE_DROITE,
            Articulation.COUDE_DROIT, Articulation.POIGNET_DROIT);

    private final String libelle;
    private final List<Articulation> articulations;

    Chaine(String libelle, Articulation... articulations) {
        this.libelle = libelle;
        this.articulations = List.of(articulations);
    }

    public List<Articulation> articulations() {
        return articulations;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
