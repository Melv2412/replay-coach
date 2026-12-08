package ci.esatic.projet2.app;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.ServerSocket;

import org.junit.jupiter.api.Test;

import ci.esatic.projet2.iotclient.ClientIot;

/**
 * L'application ne dépend pas du microservice IoT : elle ne l'embarque pas, et sans lui elle
 * apprend en moins de 2 secondes qu'il est absent (le panneau capteur est alors simplement masqué).
 */
class IndependanceIotTest {

    @Test
    void a1_leServiceNEstPasEmbarqueDansLApplication() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("ci.esatic.projet2.iotservice.ServiceIot"));
    }

    @Test
    void a2_sansServiceLApplicationLeSaitVite() throws Exception {
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        System.setProperty("projet2.iot.url", "http://localhost:" + port);
        try {
            long debut = System.currentTimeMillis();
            assertTrue(ClientIot.parDefaut().sante().isEmpty());
            assertTrue(System.currentTimeMillis() - debut < 2000);
        } finally {
            System.clearProperty("projet2.iot.url");
        }
    }
}
