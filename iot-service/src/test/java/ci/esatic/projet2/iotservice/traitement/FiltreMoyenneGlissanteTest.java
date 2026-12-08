package ci.esatic.projet2.iotservice.traitement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur.Mesure;

class FiltreMoyenneGlissanteTest {

    @Test
    void moyenneDesDernieresMesures() {
        FiltreMoyenneGlissante f = new FiltreMoyenneGlissante(3);
        assertEquals(3, f.appliquer(new Mesure(1, 0, 0, 0, 0, 3, 0)).gy(), 1e-9);
        assertEquals(4.5, f.appliquer(new Mesure(2, 0, 0, 0, 0, 6, 0)).gy(), 1e-9);
        assertEquals(6, f.appliquer(new Mesure(3, 0, 0, 0, 0, 9, 0)).gy(), 1e-9);
        // la 1re valeur (3) sort de la fenêtre
        Mesure m = f.appliquer(new Mesure(4, 0, 0, 0, 0, 12, 0));
        assertEquals(9, m.gy(), 1e-9);
        assertEquals(4, m.tMs());
    }

    @Test
    void reinitialiserOublieLHistorique() {
        FiltreMoyenneGlissante f = new FiltreMoyenneGlissante(5);
        f.appliquer(new Mesure(1, 100, 0, 0, 0, 0, 0));
        f.reinitialiser();
        assertEquals(2, f.appliquer(new Mesure(2, 2, 0, 0, 0, 0, 0)).ax(), 1e-9);
    }
}
