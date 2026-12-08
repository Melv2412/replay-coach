package ci.esatic.projet2.iotservice.session;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import ci.esatic.projet2.iotservice.protocole.MessageCapteur.Mesure;
import ci.esatic.projet2.iotservice.stockage.BaseIot;

/**
 * Enregistrement des sessions.
 *
 * Les mesures arrivent à 100 Hz : on ne les écrit pas une par une. Elles sont mises dans une file,
 * et un THREAD D'ÉCRITURE les enregistre par lots toutes les 200 ms. Le thread de réception UDP
 * n'attend donc jamais la base de données.
 */
public final class GestionnaireSessions implements AutoCloseable {

    private static final int TAILLE_LOT = 500;

    /** Une écriture en attente : un lot de mesures, ou un événement. */
    private sealed interface Ecriture permits EcritureMesure, EcritureEvenement, Synchro {
    }

    private record EcritureMesure(long session, Mesure mesure) implements Ecriture {
    }

    private record EcritureEvenement(long session, long tMs, String type) implements Ecriture {
    }

    /** Marqueur placé dans la file pour attendre que tout ce qui précède soit écrit. */
    private record Synchro(java.util.concurrent.CountDownLatch fait) implements Ecriture {
    }

    private final BaseIot base;
    private final BlockingQueue<Ecriture> file = new LinkedBlockingQueue<>();
    private final Thread ecrivain;
    private volatile Long sessionEnCours;
    private volatile boolean actif = true;

    private final int sessionsReparees;

    public GestionnaireSessions(BaseIot base) {
        this.base = base;
        try {
            this.sessionsReparees = base.cloturerSessionsOrphelines();
        } catch (SQLException e) {
            throw new IllegalStateException("Base du service IoT illisible : " + e.getMessage(), e);
        }
        this.ecrivain = new Thread(this::boucleEcriture, "ecriture-sessions");
        this.ecrivain.setDaemon(true);
        this.ecrivain.start();
    }

    /** Démarre une session (ou renvoie celle en cours). */
    public synchronized long demarrer() throws SQLException {
        if (sessionEnCours != null) {
            return sessionEnCours;
        }
        sessionEnCours = base.creerSession(Instant.now());
        return sessionEnCours;
    }

    /** Arrête la session si c'est celle en cours ; attend que toutes ses mesures soient écrites. */
    public synchronized boolean arreter(long id) throws SQLException {
        if (sessionEnCours == null || sessionEnCours != id) {
            return false;
        }
        sessionEnCours = null;
        vider();
        base.terminerSession(id, Instant.now());
        return true;
    }

    /** Sessions laissées ouvertes par un arrêt brutal et clôturées au démarrage. */
    public int sessionsReparees() {
        return sessionsReparees;
    }

    public Long sessionEnCours() {
        return sessionEnCours;
    }

    public void mesure(Mesure m) {
        Long s = sessionEnCours;
        if (s != null) {
            file.offer(new EcritureMesure(s, m));
        }
    }

    public void evenement(long tMs, String type) {
        Long s = sessionEnCours;
        if (s != null) {
            file.offer(new EcritureEvenement(s, tMs, type));
        }
    }

    /** Attend que tout ce qui est dans la file soit écrit en base. */
    public void vider() {
        java.util.concurrent.CountDownLatch fait = new java.util.concurrent.CountDownLatch(1);
        file.offer(new Synchro(fait));
        try {
            fait.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void boucleEcriture() {
        List<Ecriture> lot = new ArrayList<>();
        while (actif || !file.isEmpty()) {
            try {
                Ecriture premiere = file.poll(200, TimeUnit.MILLISECONDS);
                if (premiere == null) {
                    continue;
                }
                lot.add(premiere);
                file.drainTo(lot, TAILLE_LOT);
                ecrire(lot);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (SQLException e) {
                System.err.println("[iot-service] Écriture en base impossible : " + e.getMessage());
            } finally {
                lot.clear();
            }
        }
    }

    private void ecrire(List<Ecriture> lot) throws SQLException {
        List<Mesure> mesures = new ArrayList<>();
        long sessionMesures = -1;
        for (Ecriture e : lot) {
            switch (e) {
                case EcritureMesure m -> {
                    if (sessionMesures != -1 && sessionMesures != m.session()) {
                        base.insererMesures(sessionMesures, mesures);
                        mesures.clear();
                    }
                    sessionMesures = m.session();
                    mesures.add(m.mesure());
                }
                case EcritureEvenement ev -> {
                    base.insererEvenement(ev.session(), ev.tMs(), ev.type());
                    if ("FLASH".equals(ev.type())) {
                        base.definirFlashSiAbsent(ev.session(), ev.tMs());
                    }
                }
                case Synchro s -> {
                    if (!mesures.isEmpty()) {
                        base.insererMesures(sessionMesures, mesures);
                        mesures.clear();
                    }
                    s.fait().countDown();
                }
            }
        }
        if (!mesures.isEmpty()) {
            base.insererMesures(sessionMesures, mesures);
        }
    }

    @Override
    public void close() {
        Long s = sessionEnCours;
        if (s != null) {
            try {
                arreter(s);
            } catch (SQLException e) {
                System.err.println("[iot-service] Fermeture de la session impossible : " + e.getMessage());
            }
        }
        actif = false;
        try {
            ecrivain.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
