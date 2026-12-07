package ci.esatic.projet2.core.calcul;

/** Façon de calculer les positions entre deux images clés. */
public enum ModeInterpolation {
    /** Déplacement en ligne droite, à vitesse constante, entre deux images clés. */
    LINEAIRE,
    /** Déplacement lissé : la trajectoire et la vitesse tiennent compte des images clés voisines. */
    LISSE
}
