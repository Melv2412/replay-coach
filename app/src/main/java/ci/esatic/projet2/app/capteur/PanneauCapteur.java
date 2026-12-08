package ci.esatic.projet2.app.capteur;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

import ci.esatic.projet2.app.AppContexte;
import ci.esatic.projet2.app.lecteur.LecteurAnnoteVue;
import ci.esatic.projet2.core.calcul.Recalage;
import ci.esatic.projet2.core.modele.LienCapteur;
import ci.esatic.projet2.core.modele.Marqueur;
import ci.esatic.projet2.core.modele.Media;
import ci.esatic.projet2.core.modele.SourceMarqueur;
import ci.esatic.projet2.iotclient.ClientIot;
import ci.esatic.projet2.iotclient.IotTypes.DonneesSession;
import ci.esatic.projet2.iotclient.IotTypes.EtatService;
import ci.esatic.projet2.iotclient.IotTypes.MesureDirecte;
import ci.esatic.projet2.iotclient.IotTypes.SessionCapteur;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Panneau capteur sous la vidéo (étape 11). Il n'apparaît que si le service IoT répond.
 *
 * Parcours type :
 *  1. « ● Enregistrer » pendant qu'on filme le geste (la LED flashe avec un appui long sur le bouton) ;
 *  2. importer la vidéo dans le module, l'ouvrir ici, choisir la session et « Associer » ;
 *  3. se placer sur l'image où le flash est visible et « Recaler sur le flash » ;
 *  4. la courbe défile sous la vidéo, alignée sur le geste.
 */
public final class PanneauCapteur extends VBox {

    private static final DateTimeFormatter HEURE =
            DateTimeFormatter.ofPattern("d MMM HH:mm:ss", Locale.FRENCH).withZone(ZoneId.systemDefault());

    private final ClientIot client;
    private final AppContexte contexte;
    private final Media media;
    private final LecteurAnnoteVue lecteur;
    private final GraphiqueCapteur graphique = new GraphiqueCapteur();
    private final ExecutorService reseau = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "reseau-iot");
        t.setDaemon(true);
        return t;
    });

    private final Label etat = new Label("Connexion au service IoT…");
    private final Label message = new Label();
    private final Button enregistrer = new Button("● Enregistrer une session");
    private final ToggleButton direct = new ToggleButton("Direct");
    private final ComboBox<SessionCapteur> choixSession = new ComboBox<>();
    private final Timeline rafraichissement;

    private Long sessionEnCours;
    /** Le panneau n'est créé que si le service répond : il est donc disponible au départ. */
    private boolean serviceDisponible = true;
    private LienCapteur lien;
    private DonneesSession donnees;
    private ClientIot.Abonnement abonnement;

    public PanneauCapteur(ClientIot client, AppContexte contexte, Media media, LecteurAnnoteVue lecteur) {
        super(8);
        this.client = client;
        this.contexte = contexte;
        this.media = media;
        this.lecteur = lecteur;
        construire();
        lecteur.setEcouteurTemps(graphique::setTempsVideo);
        rafraichissement = new Timeline(new KeyFrame(Duration.seconds(1), e -> majEtat()));
        rafraichissement.setCycleCount(Timeline.INDEFINITE);
        rafraichissement.play();
        majEtat();
        chargerInitial();
    }

    // ================================================================ construction

    private void construire() {
        Label titre = new Label("Capteur");
        titre.getStyleClass().add("titre-bloc");
        etat.getStyleClass().add("sous-titre");
        message.getStyleClass().add("sous-titre");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        enregistrer.setOnAction(e -> basculerEnregistrement());
        direct.setOnAction(e -> basculerDirect(direct.isSelected()));
        HBox ligne1 = new HBox(10, titre, etat, espace, enregistrer, direct);
        ligne1.setAlignment(Pos.CENTER_LEFT);

        choixSession.setPromptText("Choisir une session");
        choixSession.setPrefWidth(250);
        choixSession.setCellFactory(v -> new CelluleSession());
        choixSession.setButtonCell(new CelluleSession());
        Button associer = new Button("Associer à la vidéo");
        associer.setOnAction(e -> associer());
        Button recaler = new Button("Recaler sur le flash");
        recaler.setOnAction(e -> recaler());
        Button versMarqueurs = new Button("Boutons → marqueurs");
        versMarqueurs.setOnAction(e -> boutonsVersMarqueurs());
        Button rejouer = new Button("Rejouer");
        rejouer.setOnAction(e -> rejouer());
        Button delier = new Button("Délier");
        delier.getStyleClass().addAll("discret", "danger");
        delier.setOnAction(e -> delier());
        HBox ligne2 = new HBox(8, choixSession, associer, recaler, versMarqueurs, rejouer, delier);
        ligne2.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(ligne1, ligne2, graphique, message);
        getStyleClass().add("panneau");
    }

    private static final class CelluleSession extends ListCell<SessionCapteur> {
        @Override
        protected void updateItem(SessionCapteur s, boolean vide) {
            super.updateItem(s, vide);
            setText(vide || s == null ? null : libelle(s));
        }
    }

    private static String libelle(SessionCapteur s) {
        String quand = s.debut() == null ? "" : HEURE.format(Instant.parse(s.debut()));
        return "Session " + s.id() + " · " + quand + " · "
                + String.format(Locale.FRANCE, "%.1f s", s.dureeMs() / 1000.0)
                + (s.enCours() ? " · en cours" : "") + (s.tFlashMs() == null ? "" : " · flash");
    }

    // ================================================================ réseau (hors thread JavaFX)

    private <T> void enArrierePlan(Supplier<T> travail, Consumer<T> ensuite) {
        CompletableFuture.supplyAsync(travail, reseau).whenComplete((r, e) -> Platform.runLater(() -> {
            if (e != null) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                afficher(cause.getMessage());
            } else {
                ensuite.accept(r);
            }
        }));
    }

    private record Arret(SessionCapteur fin, List<SessionCapteur> sessions) {
    }

    private record Initial(List<SessionCapteur> sessions, Optional<LienCapteur> lien, DonneesSession donnees) {
    }

    private void chargerInitial() {
        enArrierePlan(() -> {
            List<SessionCapteur> sessions = client.sessions();
            Optional<LienCapteur> l = contexte.depot().liensCapteur().trouver(media.getId());
            DonneesSession d = l.map(x -> client.donnees(x.sessionId())).orElse(null);
            return new Initial(sessions, l, d);
        }, init -> {
            choixSession.getItems().setAll(init.sessions());
            init.lien().ifPresent(l -> {
                lien = l;
                donnees = init.donnees();
                init.sessions().stream().filter(s -> s.id() == l.sessionId()).findFirst()
                        .ifPresent(choixSession::setValue);
                graphique.afficherSession(donnees, l.decalageMs());
                afficher("Session " + l.sessionId() + " associée à cette vidéo.");
            });
        });
    }

    private void majEtat() {
        enArrierePlan(client::sante, sante -> {
            if (sante.isEmpty()) {
                etat.setText("Service IoT arrêté · la vidéo et les annotations restent utilisables");
                enregistrer.setDisable(true);
                serviceDisponible = false;
                return;
            }
            if (!serviceDisponible) {
                // Le service a été relancé : on recharge la liste des sessions, sans rouvrir la vidéo.
                serviceDisponible = true;
                enArrierePlan(client::sessions, liste -> {
                    SessionCapteur choisie = choixSession.getValue();
                    choixSession.getItems().setAll(liste);
                    if (choisie != null) {
                        liste.stream().filter(x -> x.id() == choisie.id()).findFirst().ifPresent(choixSession::setValue);
                    }
                    afficher("Service IoT de nouveau disponible.");
                });
            }
            EtatService s = sante.get();
            enregistrer.setDisable(false);
            sessionEnCours = s.sessionEnCours();
            enregistrer.setText(sessionEnCours == null ? "● Enregistrer une session" : "■ Arrêter la session " + sessionEnCours);
            StringBuilder texte = new StringBuilder();
            if (s.capteurConnecte()) {
                texte.append("Capteur connecté · ").append(String.format(Locale.FRANCE, "%.0f mesures/s", s.frequenceHz()));
                if (s.rssiDbm() != null) {
                    texte.append(" · Wi-Fi ").append(s.rssiDbm()).append(" dBm");
                }
                if (s.batteriePourcent() != null) {
                    texte.append(" · batterie ").append(s.batteriePourcent()).append(" %");
                }
            } else {
                texte.append("Service IoT actif · capteur non détecté (allume l'ESP32 ou lance le simulateur)");
            }
            if (s.rejeuEnCours()) {
                texte.append(" · rejeu en cours");
            }
            etat.setText(texte.toString());
        });
    }

    // ================================================================ actions

    private void basculerEnregistrement() {
        Long enCours = sessionEnCours;
        if (enCours == null) {
            enArrierePlan(client::demarrerSession, id -> {
                sessionEnCours = id;
                direct.setSelected(true);
                basculerDirect(true);
                afficher("Session " + id + " en cours d'enregistrement. Appui long sur le bouton du capteur = flash de recalage.");
                majEtat();
            });
        } else {
            enArrierePlan(() -> new Arret(client.arreterSession(enCours), client.sessions()), r -> {
                SessionCapteur fin = r.fin();
                List<SessionCapteur> sessions = r.sessions();
                sessionEnCours = null;
                choixSession.getItems().setAll(sessions);
                sessions.stream().filter(s -> s.id() == fin.id()).findFirst().ifPresent(choixSession::setValue);
                afficher("Session " + fin.id() + " enregistrée : " + fin.nbMesures() + " mesures. Choisis-la puis « Associer ».");
                majEtat();
            });
        }
    }

    private void basculerDirect(boolean actif) {
        if (actif) {
            graphique.passerEnDirect();
            if (abonnement == null) {
                abonnement = client.ecouter(m -> {
                    if (m instanceof MesureDirecte md) {
                        graphique.recevoir(md.mesure());
                    }
                }, () -> Platform.runLater(() -> {
                    abonnement = null;
                    direct.setSelected(false);
                    basculerDirect(false);
                    afficher("Flux en direct interrompu (service IoT arrêté ?).");
                }));
            }
        } else {
            if (abonnement != null) {
                abonnement.close();
                abonnement = null;
            }
            graphique.quitterDirect();
            if (donnees != null && lien != null) {
                graphique.afficherSession(donnees, lien.decalageMs());
            }
        }
    }

    private void associer() {
        SessionCapteur s = choixSession.getValue();
        if (s == null) {
            afficher("Choisis d'abord une session.");
            return;
        }
        enArrierePlan(() -> client.donnees(s.id()), d -> {
            if (d.mesures().isEmpty()) {
                afficher("Cette session ne contient aucune mesure.");
                return;
            }
            long decalage = Recalage.decalageParDefaut(d.mesures().get(0).tMs());
            LienCapteur nouveau = new LienCapteur(media.getId(), s.id(), decalage);
            contexte.taches().lancer(() -> {
                contexte.depot().liensCapteur().enregistrer(nouveau);
                return nouveau;
            }, l -> {
                lien = l;
                donnees = d;
                direct.setSelected(false);
                basculerDirect(false);
                graphique.afficherSession(d, decalage);
                afficher(d.session().tFlashMs() == null
                        ? "Associée. Pas de flash dans cette session : la courbe commence au début de la vidéo."
                        : "Associée. Place-toi sur l'image où l'on voit le flash, puis « Recaler sur le flash ».");
            });
        });
    }

    private void recaler() {
        if (lien == null || donnees == null) {
            afficher("Associe d'abord une session à cette vidéo.");
            return;
        }
        Long tFlash = donnees.session().tFlashMs();
        if (tFlash == null) {
            afficher("Cette session ne contient pas de flash : recalage impossible.");
            return;
        }
        long decalage = Recalage.decalageParFlash(lecteur.tempsActuelMs(), tFlash);
        LienCapteur nouveau = lien.avecDecalage(decalage);
        contexte.taches().lancer(() -> {
            contexte.depot().liensCapteur().enregistrer(nouveau);
            return nouveau;
        }, l -> {
            lien = l;
            graphique.setDecalage(decalage);
            afficher("Recalé : le flash du capteur est maintenant à " + formater(lecteur.tempsActuelMs()) + " dans la vidéo.");
        });
    }

    private void boutonsVersMarqueurs() {
        if (lien == null || donnees == null) {
            afficher("Associe d'abord une session à cette vidéo.");
            return;
        }
        List<Marqueur> nouveaux = donnees.evenements().stream()
                .filter(ev -> ev.estBouton())
                .map(ev -> new Marqueur(Math.max(0, Recalage.versTempsVideo(ev.tMs(), lien.decalageMs())),
                        "Bouton capteur", SourceMarqueur.BOUTON))
                .toList();
        lecteur.ajouterMarqueurs(nouveaux);
        afficher(nouveaux.isEmpty() ? "Aucun appui sur le bouton dans cette session."
                : nouveaux.size() + " marqueur(s) ajouté(s). Pense à « Enregistrer ».");
    }

    private void rejouer() {
        SessionCapteur s = choixSession.getValue();
        if (s == null) {
            afficher("Choisis la session à rejouer.");
            return;
        }
        direct.setSelected(true);
        basculerDirect(true);
        enArrierePlan(() -> {
            client.rejouer(s.id());
            return true;
        }, ok -> afficher("Rejeu de la session " + s.id() + " sur le flux en direct (mode secours, sans capteur)."));
    }

    private void delier() {
        if (lien == null) {
            return;
        }
        contexte.taches().lancer(() -> contexte.depot().liensCapteur().supprimer(media.getId()), ok -> {
            lien = null;
            donnees = null;
            graphique.vider();
            afficher("La vidéo n'est plus liée à une session.");
        });
    }

    // ================================================================ utilitaires

    private void afficher(String texte) {
        message.setText(texte == null ? "" : texte);
    }

    private static String formater(long ms) {
        return String.format(Locale.ROOT, "%02d:%02d.%03d", ms / 60000, (ms / 1000) % 60, ms % 1000);
    }

    /** À appeler quand l'écran se ferme. */
    public void fermer() {
        rafraichissement.stop();
        if (abonnement != null) {
            abonnement.close();
        }
        graphique.arreter();
        lecteur.setEcouteurTemps(null);
        reseau.shutdownNow();
    }
}
