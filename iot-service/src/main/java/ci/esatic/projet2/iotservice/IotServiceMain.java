package ci.esatic.projet2.iotservice;

import java.nio.file.Path;

import ci.esatic.projet2.iotservice.stockage.BaseIot;

/**
 * Lancement du microservice IoT (processus séparé de l'application).
 *
 * Options : --http 7070  --udp 4210  --base chemin/vers/iot-service.db
 * Par défaut, la base est dans ~/.projet2/iot-service.db.
 */
public final class IotServiceMain {

    public static final int PORT_HTTP = 7070;
    public static final int PORT_UDP = 4210;

    private IotServiceMain() {
    }

    public static void main(String[] args) throws Exception {
        int http = PORT_HTTP;
        int udp = PORT_UDP;
        Path fichierBase = Path.of(System.getProperty("user.home"), ".projet2", "iot-service.db");
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--http" -> http = Integer.parseInt(args[i + 1]);
                case "--udp" -> udp = Integer.parseInt(args[i + 1]);
                case "--base" -> fichierBase = Path.of(args[i + 1]);
                default -> System.err.println("[iot-service] Option inconnue ignorée : " + args[i]);
            }
        }

        ServiceIot service;
        try {
            service = new ServiceIot(http, udp, BaseIot.ouvrir(fichierBase));
        } catch (ServiceIot.PortOccupeException e) {
            System.err.println("[iot-service] " + e.getMessage());
            System.exit(1);
            return;
        }
        if (service.sessionsReparees() > 0) {
            System.out.println("[iot-service] " + service.sessionsReparees()
                    + " session(s) interrompue(s) par un arrêt brutal ont été clôturées.");
        }
        System.out.println("[iot-service] Version " + ServiceIot.VERSION + " démarrée.");
        System.out.println("[iot-service] API HTTP : http://localhost:" + service.portHttp() + "/health");
        System.out.println("[iot-service] Capteur  : UDP port " + service.portUdp());
        System.out.println("[iot-service] Base     : " + fichierBase.toAbsolutePath());
        System.out.println("[iot-service] Ctrl+C (ou bouton Stop) pour arrêter.");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[iot-service] Arrêt…");
            service.close();
        }));
        Thread.currentThread().join(); // reste en vie jusqu'à l'arrêt
    }
}
