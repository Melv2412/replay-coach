package ci.esatic.projet2.iotservice.protocole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ParseurMessageTest {

    @Test
    void parseUneMesure() {
        var m = ParseurMessage.parser("M;15230;0.12;-9.71;0.33;12.5;-210.4;3.1").orElseThrow();
        var mesure = (MessageCapteur.Mesure) m;
        assertEquals(15230, mesure.tMs());
        assertEquals(-9.71, mesure.ay(), 1e-9);
        assertEquals(-210.4, mesure.gy(), 1e-9);
    }

    @Test
    void parseBoutonFlashEtat() {
        assertEquals(new MessageCapteur.Bouton(16010), ParseurMessage.parser("B;16010").orElseThrow());
        assertEquals(new MessageCapteur.Flash(15000), ParseurMessage.parser("F;15000").orElseThrow());
        assertEquals(new MessageCapteur.Etat(-61, 84), ParseurMessage.parser("S;-61;84").orElseThrow());
    }

    @Test
    void ignoreLesLignesInvalides() {
        assertTrue(ParseurMessage.parser(null).isEmpty());
        assertTrue(ParseurMessage.parser("").isEmpty());
        assertTrue(ParseurMessage.parser("X;12").isEmpty());
        assertTrue(ParseurMessage.parser("M;12;1;2").isEmpty());
        assertTrue(ParseurMessage.parser("M;abc;1;2;3;4;5;6").isEmpty());
        assertTrue(ParseurMessage.parser("M;1;NaN;2;3;4;5;6").isEmpty());
    }

    @Test
    void allerRetourFormaterParser() {
        var original = new MessageCapteur.Mesure(42, 1.5, -2.25, 9.81, 100.0, -50.5, 0.0);
        var relu = (MessageCapteur.Mesure) ParseurMessage.parser(ParseurMessage.formater(original)).orElseThrow();
        assertEquals(original.tMs(), relu.tMs());
        assertEquals(original.gy(), relu.gy(), 1e-2);
    }
}
