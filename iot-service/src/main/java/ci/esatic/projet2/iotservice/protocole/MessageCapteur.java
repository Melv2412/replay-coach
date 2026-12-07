package ci.esatic.projet2.iotservice.protocole;

/**
 * Message envoyé par le capteur (ESP32) en UDP.
 * Format texte, une ligne par paquet : voir docs/CAHIER_DES_CHARGES.md §8.2.
 */
public sealed interface MessageCapteur {

    /** Mesure : accélérations en m/s², vitesses de rotation en °/s. Format : M;t;ax;ay;az;gx;gy;gz */
    record Mesure(long tMs, double ax, double ay, double az, double gx, double gy, double gz)
            implements MessageCapteur {
    }

    /** Appui sur le bouton. Format : B;t */
    record Bouton(long tMs) implements MessageCapteur {
    }

    /** Flash de la LED de recalage. Format : F;t */
    record Flash(long tMs) implements MessageCapteur {
    }

    /** État du capteur. Batterie à -1 si inconnue. Format : S;rssi;batterie */
    record Etat(int rssiDbm, int batteriePourcent) implements MessageCapteur {
    }
}
