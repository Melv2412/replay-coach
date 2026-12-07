package ci.esatic.projet2.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProjetInfoTest {

    @Test
    void leTitreContientLeNomEtLaVersion() {
        String titre = ProjetInfo.titreFenetre();
        assertTrue(titre.contains(ProjetInfo.NOM));
        assertTrue(titre.contains(ProjetInfo.VERSION));
    }
}
