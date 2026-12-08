package ci.esatic.projet2.iotclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import ci.esatic.projet2.iotservice.ServiceIot;
import ci.esatic.projet2.iotservice.stockage.BaseIot;

/**
 * Tests de panne du client IoT (docs/CAHIER_DES_CHARGES.md, exigence d'indépendance de l'application).
 *
 * Règle vérifiée partout : quoi qu'il arrive au service, le client ne bloque pas l'application
 * plus de quelques secondes et ne lève qu'une seule sorte d'exception, {@link IotIndisponibleException}.
 */
class PanneClientIotTest {

    /** Délai maximal toléré pour que l'application sache que le service ne répond pas. */
    private static final long DELAI_MAX_MS = 2500;

    @Test
    void p1_serviceJamaisLance() {
        ClientIot client = new ClientIot("http://localhost:" + portLibre());
        long debut = System.currentTimeMillis();
        assertTrue(client.sante().isEmpty());
        assertTrue(System.currentTimeMillis() - debut < DELAI_MAX_MS, "sante() trop lente");

        IotIndisponibleException e = assertThrows(IotIndisponibleException.class, client::demarrerSession);
        assertTrue(e.getMessage().contains("n'est pas lancé"), e.getMessage());
        assertThrows(IotIndisponibleException.class, client::sessions);
        assertThrows(IotIndisponibleException.class, () -> client.donnees(1));
        assertThrows(IotIndisponibleException.class, () -> client.rejouer(1));
        assertThrows(IotIndisponibleException.class, () -> client.arreterSession(1));
    }

    @Test
    void p2_serviceQuiAccepteLaConnexionMaisNeRepondJamais() throws Exception {
        try (ServerSocket muet = new ServerSocket(0)) {
            Thread t = new Thread(() -> {
                try {
                    while (true) {
                        Socket s = muet.accept(); // on accepte, puis on ne répond rien
                        s.setSoTimeout(0);
                    }
                } catch (Exception fin) {
                    // socket fermée à la fin du test
                }
            });
            t.setDaemon(true);
            t.start();

            ClientIot client = new ClientIot("http://localhost:" + muet.getLocalPort());
            long debut = System.currentTimeMillis();
            assertTrue(client.sante().isEmpty());
            long duree = System.currentTimeMillis() - debut;
            assertTrue(duree < DELAI_MAX_MS, "sante() a attendu " + duree + " ms");
        }
    }

    @Test
    void p3_autreProgrammeSurLePort() throws Exception {
        HttpServer intrus = HttpServer.create(new InetSocketAddress(0), 0);
        intrus.createContext("/", e -> {
            byte[] page = "<html><body>Pas un service IoT</body></html>".getBytes(StandardCharsets.UTF_8);
            e.sendResponseHeaders(200, page.length);
            try (OutputStream o = e.getResponseBody()) {
                o.write(page);
            }
        });
        intrus.start();
        try {
            ClientIot client = new ClientIot("http://localhost:" + intrus.getAddress().getPort());
            assertTrue(client.sante().isEmpty(), "une page HTML ne doit pas passer pour le service IoT");
            assertThrows(IotIndisponibleException.class, client::sessions);
        } finally {
            intrus.stop(0);
        }
    }

    @Test
    void p4_requetesInvalidesRefuseesProprement() throws Exception {
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.enMemoire())) {
            ClientIot client = new ClientIot("http://localhost:" + service.portHttp());
            IotIndisponibleException e1 = assertThrows(IotIndisponibleException.class, () -> client.donnees(999));
            assertTrue(e1.getMessage().contains("introuvable"), e1.getMessage());
            long id = client.demarrerSession();
            client.arreterSession(id);
            IotIndisponibleException e2 = assertThrows(IotIndisponibleException.class, () -> client.arreterSession(id));
            assertTrue(e2.getMessage().contains("n'est pas en cours"), e2.getMessage());
            assertTrue(client.sante().isPresent(), "le service doit rester disponible après des erreurs");
        }
    }

    @Test
    void p5_serviceArreteEnPleinDirect() throws Exception {
        ServiceIot service = new ServiceIot(0, 0, BaseIot.enMemoire());
        ClientIot client = new ClientIot("http://localhost:" + service.portHttp());
        CountDownLatch coupe = new CountDownLatch(1);
        try (ClientIot.Abonnement a = client.ecouter(m -> { }, coupe::countDown)) {
            Thread.sleep(300);
            service.close(); // on « débranche » le service
            assertTrue(coupe.await(DELAI_MAX_MS, TimeUnit.MILLISECONDS), "la coupure du direct n'a pas été signalée");
            assertTrue(client.sante().isEmpty());
        }
    }

    @Test
    void p6_serviceRelanceSurLeMemePort() throws Exception {
        int port;
        try (ServiceIot premier = new ServiceIot(0, 0, BaseIot.enMemoire())) {
            port = premier.portHttp();
        }
        ClientIot client = new ClientIot("http://localhost:" + port);
        assertTrue(client.sante().isEmpty());
        try (ServiceIot second = new ServiceIot(port, 0, BaseIot.enMemoire())) {
            assertTrue(client.sante().isPresent(), "le même client doit retrouver le service relancé");
            assertEquals(0, client.sessions().size());
        }
    }

    @Test
    void p7_fermerLAbonnementNEstPasUnePanne() throws Exception {
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.enMemoire())) {
            ClientIot client = new ClientIot("http://localhost:" + service.portHttp());
            AtomicInteger alertes = new AtomicInteger();
            ClientIot.Abonnement a = client.ecouter(m -> { }, alertes::incrementAndGet);
            Thread.sleep(300);
            a.close();
            Thread.sleep(500);
            assertEquals(0, alertes.get(), "fermer l'écran ne doit pas afficher « service arrêté »");
        }
    }

    @Test
    void p8_messagesDirectsAbimesIgnores() {
        ClientIot client = new ClientIot("http://localhost:1");
        assertFalse(client.lireMessage("pas du json").isPresent());
        assertFalse(client.lireMessage("{\"type\":\"Z\"}").isPresent());
        assertFalse(client.lireMessage("").isPresent());
        assertTrue(client.lireMessage("{\"type\":\"B\",\"t\":12}").isPresent());
    }

    private static int portLibre() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
