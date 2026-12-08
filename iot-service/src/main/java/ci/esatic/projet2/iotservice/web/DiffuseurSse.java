package ci.esatic.projet2.iotservice.web;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;

/**
 * Flux en direct (Server-Sent Events) : chaque client garde une connexion HTTP ouverte
 * et reçoit une ligne « data: {json} » par message du capteur.
 *
 * Un client qui se déconnecte est retiré à la première écriture qui échoue.
 */
public final class DiffuseurSse {

    private final List<HttpExchange> clients = new CopyOnWriteArrayList<>();

    /** Ouvre le flux pour un nouveau client (la réponse HTTP n'est jamais terminée). */
    public void ajouter(HttpExchange echange) throws IOException {
        echange.getResponseHeaders().add("Content-Type", "text/event-stream; charset=utf-8");
        echange.getResponseHeaders().add("Cache-Control", "no-cache");
        echange.sendResponseHeaders(200, 0);
        clients.add(echange);
        envoyer(echange, ": connecte\n\n");
    }

    public void diffuser(String json) {
        String evenement = "data: " + json + "\n\n";
        for (HttpExchange client : clients) {
            envoyer(client, evenement);
        }
    }

    /** Commentaire SSE envoyé régulièrement : détecte les clients partis même sans données. */
    public void entretenir() {
        for (HttpExchange client : clients) {
            envoyer(client, ": ping\n\n");
        }
    }

    public int nombreClients() {
        return clients.size();
    }

    private void envoyer(HttpExchange client, String texte) {
        try {
            OutputStream sortie = client.getResponseBody();
            synchronized (client) {
                sortie.write(texte.getBytes(StandardCharsets.UTF_8));
                sortie.flush();
            }
        } catch (IOException e) {
            clients.remove(client);
            client.close();
        }
    }

    public void fermer() {
        for (HttpExchange client : clients) {
            client.close();
        }
        clients.clear();
    }
}
