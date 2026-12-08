package ci.esatic.projet2.iotservice.reception;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur;
import ci.esatic.projet2.iotservice.protocole.ParseurMessage;

/** Thread qui écoute le port UDP et transmet chaque message valide. Les paquets abîmés sont ignorés. */
public final class RecepteurUdp implements AutoCloseable {

    private final DatagramSocket socket;
    private final Thread thread;
    private volatile long invalides;

    public RecepteurUdp(int port, Consumer<MessageCapteur> destination) throws SocketException {
        this.socket = new DatagramSocket(port);
        // Tampon de 1 Mo : après une coupure Wi-Fi, l'ESP32 peut envoyer une rafale de paquets d'un coup.
        this.socket.setReceiveBufferSize(1 << 20);
        this.thread = new Thread(() -> boucle(destination), "reception-udp");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    public int port() {
        return socket.getLocalPort();
    }

    public long invalides() {
        return invalides;
    }

    private void boucle(Consumer<MessageCapteur> destination) {
        byte[] tampon = new byte[512];
        while (!socket.isClosed()) {
            DatagramPacket paquet = new DatagramPacket(tampon, tampon.length);
            try {
                socket.receive(paquet);
            } catch (IOException e) {
                if (socket.isClosed()) {
                    return;
                }
                continue;
            }
            String ligne = new String(paquet.getData(), 0, paquet.getLength(), StandardCharsets.UTF_8);
            ParseurMessage.parser(ligne).ifPresentOrElse(m -> {
                try {
                    destination.accept(m);
                } catch (RuntimeException e) {
                    System.err.println("[iot-service] Erreur de traitement : " + e.getMessage());
                }
            }, () -> invalides++);
        }
    }

    @Override
    public void close() {
        socket.close();
    }
}
