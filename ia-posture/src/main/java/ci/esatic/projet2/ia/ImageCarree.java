package ci.esatic.projet2.ia;

import ci.esatic.projet2.core.modele.Point;

/**
 * Prépare une image pour le modèle et ramène ses réponses dans le repère de l'image d'origine.
 *
 * Le modèle attend une image carrée. Pour ne pas déformer le corps, l'image est centrée dans un carré
 * complété de bandes noires (« letterbox »), puis réduite par interpolation bilinéaire.
 * Le calcul inverse retire ces bandes : un point du modèle redevient un point relatif de l'image affichée.
 */
public final class ImageCarree {

    private final int largeur;
    private final int hauteur;
    private final int cote;
    private final double decalageX;
    private final double decalageY;

    public ImageCarree(int largeur, int hauteur) {
        if (largeur <= 0 || hauteur <= 0) {
            throw new IllegalArgumentException("Image vide : " + largeur + " x " + hauteur);
        }
        this.largeur = largeur;
        this.hauteur = hauteur;
        this.cote = Math.max(largeur, hauteur);
        this.decalageX = (cote - largeur) / 2.0;
        this.decalageY = (cote - hauteur) / 2.0;
    }

    /**
     * Pixels ARGB (une ligne après l'autre) vers un tableau RGB de taille × taille × 3 (format NHWC,
     * valeurs 0 à 255), prêt pour le modèle.
     */
    public int[] versEntreeModele(int[] argb, int taille) {
        if (argb.length != largeur * hauteur) {
            throw new IllegalArgumentException("Attendu " + largeur * hauteur + " pixels, reçu " + argb.length);
        }
        int[] rgb = new int[taille * taille * 3];
        double echelle = (double) cote / taille;
        for (int j = 0; j < taille; j++) {
            double y = (j + 0.5) * echelle - 0.5 - decalageY;
            for (int i = 0; i < taille; i++) {
                double x = (i + 0.5) * echelle - 0.5 - decalageX;
                int k = (j * taille + i) * 3;
                if (x < -0.5 || y < -0.5 || x > largeur - 0.5 || y > hauteur - 0.5) {
                    continue; // bande noire
                }
                echantillonner(argb, x, y, rgb, k);
            }
        }
        return rgb;
    }

    /** Interpolation bilinéaire entre les 4 pixels voisins. */
    private void echantillonner(int[] argb, double x, double y, int[] sortie, int k) {
        double xc = Math.max(0, Math.min(largeur - 1, x));
        double yc = Math.max(0, Math.min(hauteur - 1, y));
        int x0 = (int) Math.floor(xc);
        int y0 = (int) Math.floor(yc);
        int x1 = Math.min(largeur - 1, x0 + 1);
        int y1 = Math.min(hauteur - 1, y0 + 1);
        double fx = xc - x0;
        double fy = yc - y0;
        int p00 = argb[y0 * largeur + x0];
        int p10 = argb[y0 * largeur + x1];
        int p01 = argb[y1 * largeur + x0];
        int p11 = argb[y1 * largeur + x1];
        for (int c = 0; c < 3; c++) {
            int decalage = 16 - 8 * c; // R, G, B
            double v = (1 - fx) * (1 - fy) * ((p00 >> decalage) & 0xFF)
                    + fx * (1 - fy) * ((p10 >> decalage) & 0xFF)
                    + (1 - fx) * fy * ((p01 >> decalage) & 0xFF)
                    + fx * fy * ((p11 >> decalage) & 0xFF);
            sortie[k + c] = (int) Math.round(v);
        }
    }

    /** Point du modèle (x, y entre 0 et 1 dans le carré) vers un point relatif de l'image d'origine. */
    public Point versImage(double xCarre, double yCarre) {
        double x = (xCarre * cote - decalageX) / largeur;
        double y = (yCarre * cote - decalageY) / hauteur;
        return new Point(borner(x), borner(y));
    }

    private static double borner(double v) {
        return Double.isNaN(v) ? 0 : Math.max(0, Math.min(1, v));
    }
}
