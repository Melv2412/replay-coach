package ci.esatic.projet2.iotservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ci.esatic.projet2.iotservice.stockage.BaseIot;

/** Tests de bout en bout : vrais paquets UDP, vraies requêtes HTTP, vrai flux SSE. */
class ServiceIotTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private ServiceIot service;
    private DatagramSocket capteur;

    @BeforeEach
    void demarrer() throws Exception {
        service = new ServiceIot(0, 0, BaseIot.enMemoire());
        capteur = new DatagramSocket();
    }

    @AfterEach
    void arreter() {
        capteur.close();
        service.close();
    }

    private void envoyer(String ligne) throws Exception {
        byte[] d = ligne.getBytes(StandardCharsets.UTF_8);
        capteur.send(new DatagramPacket(d, d.length, InetAddress.getLoopbackAddress(), service.portUdp()));
    }

    private JsonNode requete(String methode, String chemin, int codeAttendu) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create("http://localhost:" + service.portHttp() + chemin))
                .method(methode, HttpRequest.BodyPublishers.noBody()).timeout(Duration.ofSeconds(5)).build();
        HttpResponse<String> rep = http.send(r, HttpResponse.BodyHandlers.ofString());
        assertEquals(codeAttendu, rep.statusCode(), rep.body());
        return json.readTree(rep.body());
    }

    @Test
    void sessionCompleteEnregistreeEtRelue() throws Exception {
        JsonNode sante = requete("GET", "/health", 200);
        assertFalse(sante.get("capteur").get("connecte").asBoolean());

        long id = requete("POST", "/sessions/start", 200).get("id").asLong();
        envoyer("F;1000");
        for (int i = 0; i < 50; i++) {
            envoyer("M;" + (1000 + i * 10) + ";0;-9.81;0;0;" + (i == 25 ? -600 : 0) + ";0");
            Thread.sleep(1);
        }
        envoyer("B;1250");
        envoyer("ligne abîmée");
        envoyer("S;-58;77");
        Thread.sleep(300);

        sante = requete("GET", "/health", 200);
        assertTrue(sante.get("capteur").get("connecte").asBoolean());
        assertEquals(id, sante.get("sessionEnCours").asLong());
        assertEquals(-58, sante.get("capteur").get("rssiDbm").asInt());

        JsonNode resume = requete("POST", "/sessions/" + id + "/stop", 200);
        assertEquals(50, resume.get("nbMesures").asInt());
        assertEquals(1000, resume.get("tFlashMs").asLong());
        assertEquals(490, resume.get("dureeMs").asLong());

        JsonNode donnees = requete("GET", "/sessions/" + id + "/mesures", 200);
        assertEquals(50, donnees.get("mesures").size());
        assertEquals(7, donnees.get("mesures").get(0).size());
        assertEquals(2, donnees.get("evenements").size());
        assertEquals(1, requete("GET", "/sessions", 200).size());

        // la session n'est plus en cours : un 2e stop est refusé, une session inconnue n'existe pas
        requete("POST", "/sessions/" + id + "/stop", 409);
        requete("GET", "/sessions/999", 404);
        requete("GET", "/inconnu", 404);
    }

    @Test
    void sansSessionRienNEstEnregistre() throws Exception {
        envoyer("M;1;0;0;0;0;0;0");
        Thread.sleep(100);
        long id = requete("POST", "/sessions/start", 200).get("id").asLong();
        requete("POST", "/sessions/" + id + "/stop", 200);
        assertEquals(0, requete("GET", "/sessions/" + id + "/mesures", 200).get("mesures").size());
    }

    @Test
    void fluxEnDirectEtRejeu() throws Exception {
        // 1. une session courte
        long id = requete("POST", "/sessions/start", 200).get("id").asLong();
        envoyer("F;0");
        for (int i = 0; i < 20; i++) {
            envoyer("M;" + (i * 10) + ";0;0;0;0;" + i + ";0");
        }
        Thread.sleep(200);
        requete("POST", "/sessions/" + id + "/stop", 200);

        // 2. un client du flux en direct
        List<String> recus = new CopyOnWriteArrayList<>();
        HttpRequest live = HttpRequest.newBuilder(URI.create("http://localhost:" + service.portHttp() + "/live")).build();
        HttpResponse<InputStream> rep = http.send(live, HttpResponse.BodyHandlers.ofInputStream());
        Thread lecteur = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(rep.body(), StandardCharsets.UTF_8))) {
                String l;
                while ((l = in.readLine()) != null) {
                    if (l.startsWith("data: ")) {
                        recus.add(l.substring(6));
                    }
                }
            } catch (Exception e) {
                // fin du flux
            }
        });
        lecteur.setDaemon(true);
        lecteur.start();
        Thread.sleep(200);
        assertEquals(1, requete("GET", "/health", 200).get("clientsDirect").asInt());

        // 3. un message direct arrive sur le flux
        envoyer("B;5000");
        attendre(() -> recus.stream().anyMatch(s -> s.contains("\"type\":\"B\"")));

        // 4. le rejeu renvoie toute la session sur le flux (mode secours)
        requete("POST", "/sessions/" + id + "/replay", 202);
        attendre(() -> recus.stream().filter(s -> s.contains("\"type\":\"M\"")).count() >= 20);
        assertTrue(recus.stream().anyMatch(s -> s.contains("\"type\":\"F\"")));
    }

    private static void attendre(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > limite) {
                throw new AssertionError("Condition non atteinte en 5 s");
            }
            Thread.sleep(20);
        }
    }
}
