package ci.esatic.projet2.iotservice;

/**
 * Microservice IoT : processus séparé de l'application.
 * Étape 1 : il démarre seul et s'arrête proprement.
 * Étape 10 : réception UDP du capteur, sessions, API REST + WebSocket (Javalin).
 */
public final class IotServiceMain {

    public static final int PORT_HTTP = 7070;
    public static final int PORT_UDP = 4210;

    private IotServiceMain() {
    }

    public static void main(String[] args) {
        System.out.println("[iot-service] Démarrage (squelette, étape 1).");
        System.out.println("[iot-service] Ports prévus : HTTP " + PORT_HTTP + ", UDP " + PORT_UDP + ".");
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                System.out.println("[iot-service] Arrêt.")));
    }
}
