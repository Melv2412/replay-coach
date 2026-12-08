package ci.esatic.projet2.iotclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.iotclient.IotTypes.DonneesSession;
import ci.esatic.projet2.iotclient.IotTypes.MessageDirect;
import ci.esatic.projet2.iotclient.IotTypes.MesureDirecte;
import ci.esatic.projet2.iotservice.ServiceIot;
import ci.esatic.projet2.iotservice.stockage.BaseIot;

class ClientIotTest {

    @Test
    void sansServiceLaSanteEstVideEtLesAppelsEchouentProprement() {
        ClientIot client = new ClientIot("http://localhost:1"); // aucun service sur ce port
        assertTrue(client.sante().isEmpty());
        assertThrows(IotIndisponibleException.class, client::sessions);
    }

    @Test
    void sessionEtFluxEnDirectAvecUnVraiService() throws Exception {
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.enMemoire());
             DatagramSocket capteur = new DatagramSocket()) {
            ClientIot client = new ClientIot("http://localhost:" + service.portHttp() + "/");
            assertTrue(client.sante().isPresent());

            List<MessageDirect> recus = new CopyOnWriteArrayList<>();
            try (ClientIot.Abonnement abonnement = client.ecouter(recus::add, () -> { })) {
                Thread.sleep(300);
                long id = client.demarrerSession();
                envoyer(capteur, service.portUdp(), "F;2000");
                for (int i = 0; i < 30; i++) {
                    envoyer(capteur, service.portUdp(), "M;" + (2000 + i * 10) + ";0;-9.81;0;0;" + (-20 * i) + ";0");
                }
                envoyer(capteur, service.portUdp(), "B;2150");
                Thread.sleep(400);
                assertEquals(id, client.sante().orElseThrow().sessionEnCours());
                client.arreterSession(id);

                DonneesSession d = client.donnees(id);
                assertEquals(30, d.mesures().size());
                assertEquals(2000L, d.session().tFlashMs());
                assertEquals(1, d.evenements().stream().filter(IotTypes.EvenementCapteur::estBouton).count());
                assertEquals(1, client.sessions().size());
                assertTrue(recus.stream().filter(m -> m instanceof MesureDirecte).count() >= 25,
                        "mesures reçues en direct : " + recus.size());
            }
        }
    }

    private static void envoyer(DatagramSocket s, int port, String ligne) throws Exception {
        byte[] d = ligne.getBytes(StandardCharsets.UTF_8);
        s.send(new DatagramPacket(d, d.length, InetAddress.getLoopbackAddress(), port));
    }
}
