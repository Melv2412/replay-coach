package ci.esatic.projet2.ia;

/**
 * Les 17 points du corps détectés par MoveNet, dans l'ordre de sortie du modèle (format COCO).
 * Gauche et droite sont ceux de la personne filmée, pas ceux de l'écran.
 */
public enum Articulation {
    NEZ("nez"),
    OEIL_GAUCHE("œil gauche"),
    OEIL_DROIT("œil droit"),
    OREILLE_GAUCHE("oreille gauche"),
    OREILLE_DROITE("oreille droite"),
    EPAULE_GAUCHE("épaule gauche"),
    EPAULE_DROITE("épaule droite"),
    COUDE_GAUCHE("coude gauche"),
    COUDE_DROIT("coude droit"),
    POIGNET_GAUCHE("poignet gauche"),
    POIGNET_DROIT("poignet droit"),
    HANCHE_GAUCHE("hanche gauche"),
    HANCHE_DROITE("hanche droite"),
    GENOU_GAUCHE("genou gauche"),
    GENOU_DROIT("genou droit"),
    CHEVILLE_GAUCHE("cheville gauche"),
    CHEVILLE_DROITE("cheville droite");

    private final String libelle;

    Articulation(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
