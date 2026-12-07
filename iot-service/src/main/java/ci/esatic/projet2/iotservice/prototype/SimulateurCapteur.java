package ci.esatic.projet2.iotservice.prototype;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Random;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur;
import ci.esatic.projet2.iotservice.protocole.ParseurMessage;

/**
 * Simule l'ESP32 sans matériel : envoie les mêmes messages UDP que le vrai capteur.
 *
 * - 100 mesures par seconde, avec un « tir » toutes les 3 secondes
 *   (pic de rotation du poignet sur l'axe Y, autour de -600 °/s) ;
 * - un FLASH au démarrage (recalage) ;
 * - un appui BOUTON toutes les 5 secondes ;
 * - un message d'ÉTAT chaque seconde.
 *
 * Arguments optionnels : [hôte] [port]  (par défaut 127.0.0.1 4210).
 */
public final class SimulateurCapteur {

    private static final int FREQUENCE_HZ = 100;
    private static final long PERIODE_TIR_MS = 3000;

    private SimulateurCapteur() {
    }

    public static void main(String[] args) throws Exception {
        InetAddress hote = InetAddress.getByName(args.length > 0 ? args[0] : "127.0.0.1");
        int port = args.length > 1 ? Integer.parseInt(args[1]) : RecepteurUdpPrototype.PORT;
        Random bruit = new Random(42);

        try (DatagramSocket socket = new DatagramSocket()) {
            System.out.println("[simulateur] Envoi vers " + hote.getHostAddress() + ":" + port
                    + " à " + FREQUENCE_HZ + " Hz (Ctrl+C pour arrêter).");
            long debut = System.currentTimeMillis();
            envoyer(socket, hote, port, new MessageCapteur.Flash(0));

            long periodeNs = 1_000_000_000L / FREQUENCE_HZ;
            long prochain = System.nanoTime();
            long dernierEtat = 0;
            long dernierBouton = 0;

            while (true) {
                long t = System.currentTimeMillis() - debut;

                double phase = (t % PERIODE_TIR_MS) / 1000.0;          // secondes depuis le début du cycle
                double pic = Math.exp(-Math.pow((phase - 1.5) / 0.08, 2)); // pic à 1,5 s dans le cycle
                double gy = -600 * pic + bruit.nextGaussian() * 4;
                double ay = -9.81 + 12 * pic + bruit.nextGaussian() * 0.15;
                MessageCapteur.Mesure m = new MessageCapteur.Mesure(t,
                        bruit.nextGaussian() * 0.15, ay, bruit.nextGaussian() * 0.15,
                        bruit.nextGaussian() * 3, gy, bruit.nextGaussian() * 3);
                envoyer(socket, hote, port, m);

                if (t - dernierEtat >= 1000) {
                    envoyer(socket, hote, port, new MessageCapteur.Etat(-55 - bruit.nextInt(10), 90));
                    dernierEtat = t;
                }
                if (t - dernierBouton >= 5000) {
                    envoyer(socket, hote, port, new MessageCapteur.Bouton(t));
                    dernierBouton = t;
                }

                prochain += periodeNs;
                long attente = prochain - System.nanoTime();
                if (attente > 0) {
                    Thread.sleep(attente / 1_000_000, (int) (attente % 1_000_000));
                }
            }
        }
    }

    private static void envoyer(DatagramSocket socket, InetAddress hote, int port, MessageCapteur m)
            throws java.io.IOException {
        byte[] donnees = ParseurMessage.formater(m).getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(donnees, donnees.length, hote, port));
    }
}
