package ci.esatic.projet2.iotservice.prototype;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur;
import ci.esatic.projet2.iotservice.protocole.ParseurMessage;

/**
 * Simule l'ESP32 sans matériel : envoie les mêmes messages UDP que le vrai capteur.
 *
 * - 100 mesures par seconde, avec un « tir » toutes les 3 secondes
 *   (pic de rotation du poignet sur l'axe Y, autour de -600 °/s) ;
 * - un FLASH au démarrage puis toutes les 10 secondes (recalage) ;
 * - un appui BOUTON toutes les 5 secondes ;
 * - un message d'ÉTAT chaque seconde.
 *
 * Arguments optionnels : [hôte] [port]  (par défaut 127.0.0.1 4210).
 *
 * Mode fichier : --fichier demo/capteur/session-tir.txt [hôte] [port]
 *   rejoue un fichier de session (mêmes lignes que l'ESP32) à vitesse réelle, une seule fois.
 *   Les fichiers de demo/capteur/ sont synchronisés avec les vidéos de demo/videos/.
 */
public final class SimulateurCapteur {

    private static final int FREQUENCE_HZ = 100;
    private static final long PERIODE_TIR_MS = 3000;
    private static final long PERIODE_FLASH_MS = 10_000;

    private SimulateurCapteur() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length >= 2 && args[0].equals("--fichier")) {
            InetAddress h = InetAddress.getByName(args.length > 2 ? args[2] : "127.0.0.1");
            int p = args.length > 3 ? Integer.parseInt(args[3]) : RecepteurUdpPrototype.PORT;
            rejouerFichier(Path.of(args[1]), h, p);
            return;
        }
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
            long dernierFlash = 0;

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
                if (t - dernierFlash >= PERIODE_FLASH_MS) {
                    envoyer(socket, hote, port, new MessageCapteur.Flash(t));
                    dernierFlash = t;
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

    /** Rejoue un fichier de session ligne par ligne, en respectant les écarts de temps entre les lignes. */
    static void rejouerFichier(Path fichier, InetAddress hote, int port) throws Exception {
        List<String> lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8).stream()
                .filter(l -> ParseurMessage.parser(l).isPresent())
                .toList();
        System.out.println("[simulateur] Lecture de " + fichier + " : " + lignes.size() + " messages vers "
                + hote.getHostAddress() + ":" + port);
        try (DatagramSocket socket = new DatagramSocket()) {
            long premier = -1;
            long debut = System.nanoTime();
            for (String ligne : lignes) {
                long t = tempsDe(ligne);
                if (t >= 0) {
                    if (premier < 0) {
                        premier = t;
                    }
                    long attenteMs = (t - premier) - (System.nanoTime() - debut) / 1_000_000;
                    if (attenteMs > 0) {
                        Thread.sleep(attenteMs);
                    }
                }
                byte[] d = ligne.trim().getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(d, d.length, hote, port));
            }
        }
        System.out.println("[simulateur] Fin du fichier.");
    }

    /** Temps de la ligne (M, F, B) ; -1 pour une ligne d'état (S), envoyée sans attendre. */
    private static long tempsDe(String ligne) {
        return switch (ParseurMessage.parser(ligne).orElseThrow()) {
            case MessageCapteur.Mesure m -> m.tMs();
            case MessageCapteur.Bouton b -> b.tMs();
            case MessageCapteur.Flash f -> f.tMs();
            case MessageCapteur.Etat e -> -1;
        };
    }

    private static void envoyer(DatagramSocket socket, InetAddress hote, int port, MessageCapteur m)
            throws java.io.IOException {
        byte[] donnees = ParseurMessage.formater(m).getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(donnees, donnees.length, hote, port));
    }
}
