package ci.esatic.projet2.iotservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ci.esatic.projet2.iotservice.stockage.BaseIot;

/** Tests de panne du microservice IoT : capteur qui envoie n'importe quoi, ports pris, arrêt brutal. */
class PanneServiceIotTest {

    @TempDir
    Path dossier;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void s1_paquetsAbimesNeCassentPasLeService() throws Exception {
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.enMemoire());
             DatagramSocket capteur = new DatagramSocket()) {
            long id = Long.parseLong(post(service, "/sessions/start").replaceAll("\\D", ""));
            Random hasard = new Random(42);
            for (int i = 0; i < 200; i++) { // bruit : octets au hasard, lignes tronquées, valeurs absurdes
                byte[] bruit = new byte[1 + hasard.nextInt(300)];
                hasard.nextBytes(bruit);
                envoyer(capteur, service.portUdp(), bruit);
            }
            for (String ligne : new String[] {"", "M;", "M;12;a;b;c;d;e;f", "M;1;2;3", "X;1", "B", "F;-",
                    "M;1;NaN;0;0;0;0;0;0;0;0", "S;abc;def"}) {
                envoyer(capteur, service.portUdp(), ligne.getBytes(StandardCharsets.UTF_8));
            }
            Thread.sleep(200);
            for (int i = 0; i < 50; i++) { // puis de vraies mesures, au rythme du capteur (ici 500 par seconde)
                envoyer(capteur, service.portUdp(), ("M;" + (1000 + i * 10) + ";0;-9.81;0;0;0;0").getBytes(StandardCharsets.UTF_8));
                Thread.sleep(2);
            }
            Thread.sleep(500);
            post(service, "/sessions/" + id + "/stop");
            String resume = get(service, "/sessions/" + id);
            assertTrue(resume.contains("\"nbMesures\":50"), "seules les 50 vraies mesures doivent être gardées : " + resume);
            assertTrue(get(service, "/health").contains("\"connecte\":true"));
        }
    }

    @Test
    void s2_portUdpDejaPris() throws Exception {
        try (DatagramSocket occupant = new DatagramSocket(0)) {
            int port = occupant.getLocalPort();
            ServiceIot.PortOccupeException e = assertThrows(ServiceIot.PortOccupeException.class,
                    () -> new ServiceIot(0, port, BaseIot.enMemoire()));
            assertTrue(e.getMessage().contains("UDP " + port), e.getMessage());
        }
    }

    @Test
    void s3_portHttpDejaPrisEtUdpLibere() throws Exception {
        int portUdp;
        try (DatagramSocket s = new DatagramSocket(0)) {
            portUdp = s.getLocalPort();
        }
        try (ServerSocket occupant = new ServerSocket(0)) {
            int portHttp = occupant.getLocalPort();
            ServiceIot.PortOccupeException e = assertThrows(ServiceIot.PortOccupeException.class,
                    () -> new ServiceIot(portHttp, portUdp, BaseIot.enMemoire()));
            assertTrue(e.getMessage().contains("HTTP " + portHttp), e.getMessage());
        }
        // Le port UDP ouvert avant l'échec doit avoir été rendu : on peut relancer tout de suite.
        try (ServiceIot service = new ServiceIot(0, portUdp, BaseIot.enMemoire())) {
            assertEquals(portUdp, service.portUdp());
        }
    }

    @Test
    void s4_arretBrutalPendantUneSession() throws Exception {
        Path fichier = dossier.resolve("iot.db");
        // Simule un service tué pendant l'enregistrement : la session reste sans date de fin.
        long orpheline;
        try (BaseIot base = BaseIot.ouvrir(fichier)) {
            orpheline = base.creerSession(Instant.now());
        }
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.ouvrir(fichier))) {
            assertEquals(1, service.sessionsReparees());
            String resume = get(service, "/sessions/" + orpheline);
            assertTrue(resume.contains("\"fin\":\"20"), "la session doit être clôturée : " + resume);
            // et on peut en démarrer une nouvelle normalement
            String nouvelle = post(service, "/sessions/start");
            assertNotNull(nouvelle);
            assertTrue(!nouvelle.contains("\"id\":" + orpheline + "}"), nouvelle);
        }
    }

    @Test
    void s5_lesSessionsSurviventAuRedemarrage() throws Exception {
        Path fichier = dossier.resolve("iot.db");
        long id;
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.ouvrir(fichier));
             DatagramSocket capteur = new DatagramSocket()) {
            id = Long.parseLong(post(service, "/sessions/start").replaceAll("\\D", ""));
            for (int i = 0; i < 20; i++) {
                envoyer(capteur, service.portUdp(), ("M;" + (i * 10) + ";0;0;0;0;0;0").getBytes(StandardCharsets.UTF_8));
            }
            Thread.sleep(400);
            // pas d'arrêt explicite : close() du service doit clôturer et tout écrire
        }
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.ouvrir(fichier))) {
            assertEquals(0, service.sessionsReparees());
            assertTrue(get(service, "/sessions/" + id).contains("\"nbMesures\":20"));
        }
    }

    @Test
    void s6_routesInconnuesEtIdentifiantsInvalides() throws Exception {
        try (ServiceIot service = new ServiceIot(0, 0, BaseIot.enMemoire())) {
            assertEquals(404, code(service, "GET", "/n-importe-quoi"));
            assertEquals(400, code(service, "GET", "/sessions/abc"));
            assertEquals(404, code(service, "GET", "/sessions/12345"));
            assertEquals(404, code(service, "DELETE", "/health"));
            assertEquals(200, code(service, "GET", "/health"));
        }
    }

    // ================================================================ utilitaires

    private static void envoyer(DatagramSocket s, int port, byte[] d) throws Exception {
        s.send(new DatagramPacket(d, d.length, InetAddress.getLoopbackAddress(), port));
    }

    private String get(ServiceIot s, String chemin) throws Exception {
        return requete(s, "GET", chemin).body();
    }

    private String post(ServiceIot s, String chemin) throws Exception {
        return requete(s, "POST", chemin).body();
    }

    private int code(ServiceIot s, String methode, String chemin) throws Exception {
        return requete(s, methode, chemin).statusCode();
    }

    private HttpResponse<String> requete(ServiceIot s, String methode, String chemin) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create("http://localhost:" + s.portHttp() + chemin))
                .method(methode, HttpRequest.BodyPublishers.noBody()).build();
        return http.send(r, HttpResponse.BodyHandlers.ofString());
    }
}
