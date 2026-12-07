package ci.esatic.projet2.iotservice.prototype;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur;
import ci.esatic.projet2.iotservice.protocole.ParseurMessage;

/**
 * PROTOTYPE B (étape 2) : réception des messages du capteur en UDP.
 *
 * Lance ce programme, puis soit l'ESP32, soit {@link SimulateurCapteur}.
 * Chaque seconde, il affiche la fréquence reçue et la dernière mesure.
 * Les boutons, flashs et états sont affichés dès leur arrivée.
 */
public final class RecepteurUdpPrototype {

    public static final int PORT = 4210;

    private RecepteurUdpPrototype() {
    }

    public static void main(String[] args) throws SocketException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : PORT;
        AtomicInteger compteurSeconde = new AtomicInteger();
        AtomicInteger invalides = new AtomicInteger();
        MessageCapteur.Mesure[] derniere = new MessageCapteur.Mesure[1];
        double[] picGy = new double[1]; // plus forte rotation |gy| de la seconde

        try (DatagramSocket socket = new DatagramSocket(port)) {
            System.out.println("[récepteur] En écoute sur le port UDP " + port + " (Ctrl+C pour arrêter).");

            Thread affichage = new Thread(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        return;
                    }
                    int n = compteurSeconde.getAndSet(0);
                    MessageCapteur.Mesure m = derniere[0];
                    double pic = picGy[0];
                    picGy[0] = 0;
                    System.out.printf("[récepteur] %3d mesures/s | pic |gy| = %6.1f °/s%s | invalides: %d | dernière: %s%n",
                            n, pic, pic > 300 ? "  <-- geste détecté" : "", invalides.get(),
                            m == null ? "-" : resume(m));
                }
            }, "affichage-stats");
            affichage.setDaemon(true);
            affichage.start();

            byte[] tampon = new byte[512];
            while (true) {
                DatagramPacket paquet = new DatagramPacket(tampon, tampon.length);
                try {
                    socket.receive(paquet);
                } catch (java.io.IOException e) {
                    System.out.println("[récepteur] Erreur de réception : " + e.getMessage());
                    continue;
                }
                String ligne = new String(paquet.getData(), 0, paquet.getLength(), StandardCharsets.UTF_8);
                var message = ParseurMessage.parser(ligne);
                if (message.isEmpty()) {
                    invalides.incrementAndGet();
                    continue;
                }
                switch (message.get()) {
                    case MessageCapteur.Mesure m -> {
                        derniere[0] = m;
                        picGy[0] = Math.max(picGy[0], Math.abs(m.gy()));
                        compteurSeconde.incrementAndGet();
                    }
                    case MessageCapteur.Bouton b -> System.out.println("[récepteur] BOUTON à t=" + b.tMs() + " ms");
                    case MessageCapteur.Flash f -> System.out.println("[récepteur] FLASH LED à t=" + f.tMs() + " ms");
                    case MessageCapteur.Etat s -> System.out.println("[récepteur] État : Wi-Fi " + s.rssiDbm()
                            + " dBm, batterie " + (s.batteriePourcent() < 0 ? "inconnue" : s.batteriePourcent() + " %")
                            + " (depuis " + paquet.getAddress().getHostAddress() + ")");
                }
            }
        }
    }

    private static String resume(MessageCapteur.Mesure m) {
        return String.format("t=%d ms, gy=%.1f °/s, |a|=%.2f m/s²", m.tMs(), m.gy(),
                Math.sqrt(m.ax() * m.ax() + m.ay() * m.ay() + m.az() * m.az()));
    }
}
