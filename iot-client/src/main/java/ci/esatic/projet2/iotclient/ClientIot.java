package ci.esatic.projet2.iotclient;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ci.esatic.projet2.iotclient.IotTypes.BoutonDirect;
import ci.esatic.projet2.iotclient.IotTypes.DonneesSession;
import ci.esatic.projet2.iotclient.IotTypes.EtatDirect;
import ci.esatic.projet2.iotclient.IotTypes.EtatService;
import ci.esatic.projet2.iotclient.IotTypes.EvenementCapteur;
import ci.esatic.projet2.iotclient.IotTypes.FlashDirect;
import ci.esatic.projet2.iotclient.IotTypes.MessageDirect;
import ci.esatic.projet2.iotclient.IotTypes.MesureCapteur;
import ci.esatic.projet2.iotclient.IotTypes.MesureDirecte;
import ci.esatic.projet2.iotclient.IotTypes.SessionCapteur;

/**
 * Seul point de contact entre l'application et le microservice IoT (docs/CAHIER_DES_CHARGES.md §7.1).
 *
 * Règle d'or : si le service ne répond pas, {@link #sante()} renvoie vide et l'application masque
 * simplement le panneau capteur. Les autres méthodes lèvent {@link IotIndisponibleException}.
 * Toutes ces méthodes font du réseau : les appeler hors du thread JavaFX.
 */
public final class ClientIot {

    /** Adresse par défaut, modifiable au lancement : -Dprojet2.iot.url=http://192.168.1.20:7070 */
    public static final String URL_PAR_DEFAUT = "http://localhost:7070";
    private static final Duration DELAI_SANTE = Duration.ofMillis(700);
    /** 2 tentatives de 700 ms : reste sous les 2,5 s exigés (CAHIER_DES_CHARGES.md, BNF-11). */
    private static final int TENTATIVES_SANTE = 2;
    private static final Duration DELAI_REQUETE = Duration.ofSeconds(10);

    private final String base;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final ObjectMapper json = new ObjectMapper();

    public ClientIot(String urlBase) {
        this.base = urlBase.replaceAll("/+$", "");
    }

    public static ClientIot parDefaut() {
        return new ClientIot(System.getProperty("projet2.iot.url", URL_PAR_DEFAUT));
    }

    public String url() {
        return base;
    }

    // ================================================================ API REST

    /**
     * État du service et du capteur, ou vide si le service n'est pas lancé. Ne lève jamais d'exception.
     *
     * <p>La toute première requête d'une JVM (chargement des classes HTTP et JSON, côté client comme côté
     * service) peut dépasser {@link #DELAI_SANTE}. On refait donc une seule tentative, uniquement si la
     * première a expiré : un service absent reste détecté tout de suite, un service muet en ~1,4 s.
     */
    public Optional<EtatService> sante() {
        for (int tentative = 1; ; tentative++) {
            try {
                JsonNode r = envoyer("GET", "/health", DELAI_SANTE);
                JsonNode c = r.path("capteur");
                return Optional.of(new EtatService(c.path("connecte").asBoolean(), c.path("frequenceHz").asDouble(),
                        entierOuNull(c.get("rssiDbm")), entierOuNull(c.get("batteriePourcent")),
                        longOuNull(r.get("sessionEnCours")), r.path("rejeuEnCours").asBoolean()));
            } catch (IotIndisponibleException e) {
                boolean delaiDepasse = e.getCause() instanceof HttpTimeoutException;
                if (!delaiDepasse || tentative >= TENTATIVES_SANTE) {
                    return Optional.empty();
                }
            }
        }
    }

    public long demarrerSession() {
        return envoyer("POST", "/sessions/start", DELAI_REQUETE).path("id").asLong();
    }

    public SessionCapteur arreterSession(long id) {
        return session(envoyer("POST", "/sessions/" + id + "/stop", DELAI_REQUETE));
    }

    public List<SessionCapteur> sessions() {
        List<SessionCapteur> liste = new ArrayList<>();
        envoyer("GET", "/sessions", DELAI_REQUETE).forEach(n -> liste.add(session(n)));
        return liste;
    }

    public DonneesSession donnees(long id) {
        JsonNode r = envoyer("GET", "/sessions/" + id + "/mesures", DELAI_REQUETE);
        List<MesureCapteur> mesures = new ArrayList<>();
        for (JsonNode m : r.path("mesures")) {
            mesures.add(new MesureCapteur(m.get(0).asLong(), m.get(1).asDouble(), m.get(2).asDouble(),
                    m.get(3).asDouble(), m.get(4).asDouble(), m.get(5).asDouble(), m.get(6).asDouble()));
        }
        List<EvenementCapteur> evenements = new ArrayList<>();
        for (JsonNode e : r.path("evenements")) {
            evenements.add(new EvenementCapteur(e.path("tMs").asLong(), e.path("type").asText()));
        }
        return new DonneesSession(session(r.path("session")), mesures, evenements);
    }

    /** Mode secours : le service rejoue la session sur le flux en direct, comme si le capteur l'envoyait. */
    public void rejouer(long id) {
        envoyer("POST", "/sessions/" + id + "/replay", DELAI_REQUETE);
    }

    // ================================================================ flux en direct (SSE)

    /** Abonnement au flux en direct ; à fermer quand l'écran disparaît. */
    public final class Abonnement implements AutoCloseable {

        private final CompletableFuture<HttpResponse<Stream<String>>> reponse;
        private volatile Stream<String> lignes;
        private volatile boolean ferme;

        private Abonnement(Consumer<MessageDirect> destination, Runnable quandCoupe) {
            HttpRequest r = HttpRequest.newBuilder(URI.create(base + "/live")).GET().build();
            reponse = http.sendAsync(r, HttpResponse.BodyHandlers.ofLines());
            reponse.thenAcceptAsync(rep -> {
                lignes = rep.body();
                try {
                    lignes.forEach(l -> {
                        if (l.startsWith("data: ")) {
                            lireMessage(l.substring(6)).ifPresent(destination);
                        }
                    });
                } catch (RuntimeException e) {
                    // connexion coupée
                }
                if (!ferme) {
                    quandCoupe.run();
                }
            }).exceptionally(e -> {
                if (!ferme) {
                    quandCoupe.run();
                }
                return null;
            });
        }

        @Override
        public void close() {
            ferme = true;
            Stream<String> l = lignes;
            if (l != null) {
                l.close();
            }
            reponse.cancel(true);
        }
    }

    /**
     * S'abonne au flux en direct.
     *
     * @param destination appelé pour chaque message, sur un thread du client HTTP (pas le thread JavaFX)
     * @param quandCoupe  appelé si la connexion est perdue (service arrêté…)
     */
    public Abonnement ecouter(Consumer<MessageDirect> destination, Runnable quandCoupe) {
        return new Abonnement(destination, quandCoupe);
    }

    Optional<MessageDirect> lireMessage(String texte) {
        try {
            JsonNode n = json.readTree(texte);
            return switch (n.path("type").asText()) {
                case "M" -> Optional.of(new MesureDirecte(new MesureCapteur(n.path("t").asLong(),
                        n.path("ax").asDouble(), n.path("ay").asDouble(), n.path("az").asDouble(),
                        n.path("gx").asDouble(), n.path("gy").asDouble(), n.path("gz").asDouble())));
                case "B" -> Optional.of(new BoutonDirect(n.path("t").asLong()));
                case "F" -> Optional.of(new FlashDirect(n.path("t").asLong()));
                case "S" -> Optional.of(new EtatDirect(entierOuNull(n.get("rssi")), entierOuNull(n.get("batterie"))));
                default -> Optional.empty();
            };
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    // ================================================================ interne

    private JsonNode envoyer(String methode, String chemin, Duration delai) {
        HttpRequest r = HttpRequest.newBuilder(URI.create(base + chemin))
                .method(methode, HttpRequest.BodyPublishers.noBody())
                .timeout(delai)
                .build();
        try {
            HttpResponse<String> rep = http.send(r, HttpResponse.BodyHandlers.ofString());
            JsonNode corps = json.readTree(rep.body());
            if (rep.statusCode() >= 400) {
                throw new IotIndisponibleException("Service IoT : " + corps.path("erreur").asText("erreur " + rep.statusCode()), null);
            }
            return corps;
        } catch (ConnectException e) {
            throw new IotIndisponibleException("Le service IoT n'est pas lancé (" + base + ")", e);
        } catch (IOException e) {
            throw new IotIndisponibleException("Service IoT injoignable : " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IotIndisponibleException("Requête interrompue", e);
        }
    }

    private static SessionCapteur session(JsonNode n) {
        return new SessionCapteur(n.path("id").asLong(), n.path("debut").asText(null),
                n.hasNonNull("fin") ? n.get("fin").asText() : null,
                n.hasNonNull("frequenceHz") ? n.get("frequenceHz").asDouble() : null,
                longOuNull(n.get("tFlashMs")), n.path("nbMesures").asInt(), n.path("dureeMs").asLong());
    }

    private static Integer entierOuNull(JsonNode n) {
        return n == null || n.isNull() ? null : n.asInt();
    }

    private static Long longOuNull(JsonNode n) {
        return n == null || n.isNull() ? null : n.asLong();
    }
}
