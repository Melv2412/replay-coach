package ci.esatic.projet2.iotservice;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur;
import ci.esatic.projet2.iotservice.protocole.MessageCapteur.Mesure;
import ci.esatic.projet2.iotservice.reception.RecepteurUdp;
import ci.esatic.projet2.iotservice.session.GestionnaireSessions;
import ci.esatic.projet2.iotservice.stockage.BaseIot;
import ci.esatic.projet2.iotservice.traitement.EtatCapteur;
import ci.esatic.projet2.iotservice.traitement.FiltreMoyenneGlissante;
import ci.esatic.projet2.iotservice.web.DiffuseurSse;

/**
 * Le microservice IoT assemblé : réception UDP → filtre → sessions (SQLite) + flux en direct (SSE),
 * et une API HTTP pour l'application (docs/CAHIER_DES_CHARGES.md §8.4).
 *
 * <pre>
 * GET  /health                 état du service et du capteur
 * POST /sessions/start         démarre l'enregistrement d'une session → {"id": …}
 * POST /sessions/{id}/stop     arrête la session
 * GET  /sessions               liste des sessions
 * GET  /sessions/{id}          résumé d'une session
 * GET  /sessions/{id}/mesures  mesures et événements d'une session
 * POST /sessions/{id}/replay   rejoue une session sur le flux en direct (mode secours, sans capteur)
 * GET  /live                   flux en direct (Server-Sent Events)
 * </pre>
 */
public final class ServiceIot implements AutoCloseable {

    public static final String VERSION = "0.1.0";

    private final ObjectMapper json = new ObjectMapper();
    private final BaseIot base;
    private final GestionnaireSessions sessions;
    private final EtatCapteur etat = new EtatCapteur();
    private final FiltreMoyenneGlissante filtre = new FiltreMoyenneGlissante(5);
    private final DiffuseurSse diffuseur = new DiffuseurSse();
    private final RecepteurUdp recepteur;
    private final HttpServer serveur;
    private final ScheduledExecutorService entretien = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "entretien-sse");
        t.setDaemon(true);
        return t;
    });
    private volatile Thread rejeu;

    /**
     * @param portHttp port de l'API (0 = port libre choisi automatiquement, utile pour les tests)
     * @param portUdp  port de réception du capteur (0 = port libre)
     * @param base     base SQLite du service
     */
    public ServiceIot(int portHttp, int portUdp, BaseIot base) throws IOException {
        this.base = base;
        this.sessions = new GestionnaireSessions(base);
        // Si un port est déjà pris, on libère ce qui a été ouvert et on explique pourquoi.
        try {
            this.recepteur = new RecepteurUdp(portUdp, m -> traiter(m, true));
        } catch (java.net.BindException e) {
            sessions.close();
            base.close();
            throw new PortOccupeException("Port UDP " + portUdp + " déjà utilisé : un autre service IoT tourne-t-il déjà ?", e);
        }
        try {
            this.serveur = HttpServer.create(new InetSocketAddress(portHttp), 0);
        } catch (java.net.BindException e) {
            recepteur.close();
            sessions.close();
            base.close();
            throw new PortOccupeException("Port HTTP " + portHttp + " déjà utilisé : un autre service IoT tourne-t-il déjà ?", e);
        }
        this.serveur.createContext("/", this::router);
        this.serveur.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "http");
            t.setDaemon(true);
            return t;
        }));
        this.serveur.start();
        entretien.scheduleAtFixedRate(diffuseur::entretenir, 2, 2, TimeUnit.SECONDS);
    }

    /** Un des deux ports est déjà pris (souvent : le service est déjà lancé dans une autre fenêtre). */
    public static final class PortOccupeException extends IOException {
        PortOccupeException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** Sessions laissées ouvertes par un arrêt brutal et clôturées au démarrage. */
    public int sessionsReparees() {
        return sessions.sessionsReparees();
    }

    public int portHttp() {
        return serveur.getAddress().getPort();
    }

    public int portUdp() {
        return recepteur.port();
    }

    // ================================================================ traitement des messages

    /** Point d'entrée de tous les messages (UDP ou rejeu). */
    synchronized void traiter(MessageCapteur message, boolean filtrer) {
        long maintenant = System.currentTimeMillis();
        Map<String, Object> sortie = new LinkedHashMap<>();
        switch (message) {
            case Mesure m -> {
                Mesure mf = filtrer ? filtre.appliquer(m) : m;
                etat.mesureRecue(maintenant);
                sessions.mesure(mf);
                sortie.put("type", "M");
                sortie.put("t", mf.tMs());
                sortie.put("ax", arrondi(mf.ax()));
                sortie.put("ay", arrondi(mf.ay()));
                sortie.put("az", arrondi(mf.az()));
                sortie.put("gx", arrondi(mf.gx()));
                sortie.put("gy", arrondi(mf.gy()));
                sortie.put("gz", arrondi(mf.gz()));
            }
            case MessageCapteur.Bouton b -> {
                etat.messageRecu(maintenant);
                sessions.evenement(b.tMs(), "BOUTON");
                sortie.put("type", "B");
                sortie.put("t", b.tMs());
            }
            case MessageCapteur.Flash f -> {
                etat.messageRecu(maintenant);
                sessions.evenement(f.tMs(), "FLASH");
                sortie.put("type", "F");
                sortie.put("t", f.tMs());
            }
            case MessageCapteur.Etat s -> {
                etat.etatRecu(s.rssiDbm(), s.batteriePourcent(), maintenant);
                sortie.put("type", "S");
                sortie.put("rssi", s.rssiDbm());
                sortie.put("batterie", s.batteriePourcent() < 0 ? null : s.batteriePourcent());
            }
        }
        if (diffuseur.nombreClients() > 0) {
            diffuseur.diffuser(versJson(sortie));
        }
    }

    private static double arrondi(double v) {
        return Math.round(v * 100) / 100.0;
    }

    // ================================================================ HTTP

    private void router(HttpExchange e) throws IOException {
        String methode = e.getRequestMethod();
        String[] p = e.getRequestURI().getPath().replaceAll("/+$", "").split("/");
        // p[0] est vide (le chemin commence par "/")
        try {
            if (p.length == 2 && p[1].equals("health") && methode.equals("GET")) {
                repondre(e, 200, sante());
            } else if (p.length == 2 && p[1].equals("live") && methode.equals("GET")) {
                diffuseur.ajouter(e); // la réponse reste ouverte
            } else if (p.length == 2 && p[1].equals("sessions") && methode.equals("GET")) {
                repondre(e, 200, base.listerSessions());
            } else if (p.length == 3 && p[1].equals("sessions") && p[2].equals("start") && methode.equals("POST")) {
                long id = sessions.demarrer();
                filtre.reinitialiser();
                repondre(e, 200, Map.of("id", id));
            } else if (p.length >= 3 && p[1].equals("sessions")) {
                routerSession(e, methode, p);
            } else {
                repondre(e, 404, Map.of("erreur", "Route inconnue : " + methode + " " + e.getRequestURI().getPath()));
            }
        } catch (NumberFormatException ex) {
            repondre(e, 400, Map.of("erreur", "Identifiant de session invalide"));
        } catch (SQLException | RuntimeException ex) {
            repondre(e, 500, Map.of("erreur", String.valueOf(ex.getMessage())));
        }
    }

    private void routerSession(HttpExchange e, String methode, String[] p) throws IOException, SQLException {
        long id = Long.parseLong(p[2]);
        Optional<BaseIot.Session> session = base.trouverSession(id);
        if (session.isEmpty()) {
            repondre(e, 404, Map.of("erreur", "Session " + id + " introuvable"));
            return;
        }
        String action = p.length == 4 ? p[3] : "";
        switch (methode + " " + action) {
            case "GET " -> repondre(e, 200, session.get());
            case "POST stop" -> {
                if (sessions.arreter(id)) {
                    repondre(e, 200, base.trouverSession(id).orElseThrow());
                } else {
                    repondre(e, 409, Map.of("erreur", "La session " + id + " n'est pas en cours"));
                }
            }
            case "GET mesures" -> {
                sessions.vider();
                List<double[]> mesures = new ArrayList<>();
                for (Mesure m : base.mesures(id)) {
                    mesures.add(new double[] {m.tMs(), m.ax(), m.ay(), m.az(), m.gx(), m.gy(), m.gz()});
                }
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("session", base.trouverSession(id).orElseThrow());
                r.put("colonnes", List.of("t", "ax", "ay", "az", "gx", "gy", "gz"));
                r.put("mesures", mesures);
                r.put("evenements", base.evenements(id));
                repondre(e, 200, r);
            }
            case "POST replay" -> {
                if (rejeu != null && rejeu.isAlive()) {
                    repondre(e, 409, Map.of("erreur", "Un rejeu est déjà en cours"));
                } else {
                    demarrerRejeu(id);
                    repondre(e, 202, Map.of("rejeu", id));
                }
            }
            default -> repondre(e, 404, Map.of("erreur", "Action inconnue : " + methode + " " + action));
        }
    }

    private Map<String, Object> sante() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("service", "iot-service");
        r.put("version", VERSION);
        r.put("capteur", etat.photo(System.currentTimeMillis()));
        r.put("sessionEnCours", sessions.sessionEnCours());
        r.put("rejeuEnCours", rejeu != null && rejeu.isAlive());
        r.put("clientsDirect", diffuseur.nombreClients());
        return r;
    }

    private void repondre(HttpExchange e, int code, Object corps) throws IOException {
        byte[] octets = versJson(corps).getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        e.sendResponseHeaders(code, octets.length);
        try (OutputStream sortie = e.getResponseBody()) {
            sortie.write(octets);
        }
    }

    private String versJson(Object o) {
        try {
            return json.writeValueAsString(o);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    // ================================================================ rejeu (mode secours)

    /** Rejoue une session à vitesse réelle, comme si le capteur l'envoyait à nouveau. */
    private void demarrerRejeu(long id) throws SQLException {
        List<MessageCapteur> messages = new ArrayList<>(base.mesures(id));
        for (BaseIot.Evenement ev : base.evenements(id)) {
            messages.add(ev.type().equals("FLASH") ? new MessageCapteur.Flash(ev.tMs()) : new MessageCapteur.Bouton(ev.tMs()));
        }
        messages.sort(Comparator.comparingLong(ServiceIot::temps));
        rejeu = new Thread(() -> {
            if (messages.isEmpty()) {
                return;
            }
            long t0 = temps(messages.get(0));
            long debut = System.currentTimeMillis();
            for (MessageCapteur m : messages) {
                long attente = (temps(m) - t0) - (System.currentTimeMillis() - debut);
                if (attente > 0) {
                    try {
                        Thread.sleep(attente);
                    } catch (InterruptedException ex) {
                        return;
                    }
                }
                traiter(m, false); // déjà filtré à l'enregistrement
            }
        }, "rejeu-session-" + id);
        rejeu.setDaemon(true);
        rejeu.start();
    }

    private static long temps(MessageCapteur m) {
        return switch (m) {
            case Mesure x -> x.tMs();
            case MessageCapteur.Bouton x -> x.tMs();
            case MessageCapteur.Flash x -> x.tMs();
            case MessageCapteur.Etat x -> 0;
        };
    }

    @Override
    public void close() {
        Thread r = rejeu;
        if (r != null) {
            r.interrupt();
        }
        entretien.shutdownNow();
        recepteur.close();
        diffuseur.fermer();
        serveur.stop(0);
        sessions.close();
        base.close();
    }
}
