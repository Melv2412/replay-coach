package ci.esatic.projet2.core.calcul;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RecalageTest {

    @Test
    void leFlashTombeAuMemeInstantDesDeuxCotes() {
        // Le capteur a flashé à 15 000 ms (depuis son démarrage) ; on voit le flash à 2 300 ms dans la vidéo.
        long decalage = Recalage.decalageParFlash(2300, 15_000);
        assertEquals(-12_700, decalage);
        assertEquals(2300, Recalage.versTempsVideo(15_000, decalage));
        // Un pic de rotation mesuré 1,2 s après le flash tombe 1,2 s après le flash dans la vidéo.
        assertEquals(3500, Recalage.versTempsVideo(16_200, decalage));
        assertEquals(16_200, Recalage.versTempsCapteur(3500, decalage));
    }

    @Test
    void sansFlashLaSessionCommenceAuDebutDeLaVideo() {
        long decalage = Recalage.decalageParDefaut(42_000);
        assertEquals(0, Recalage.versTempsVideo(42_000, decalage));
    }
}
