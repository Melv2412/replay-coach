package ci.esatic.projet2.app.capteur;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import ci.esatic.projet2.core.calcul.Recalage;
import ci.esatic.projet2.iotclient.IotTypes.DonneesSession;
import ci.esatic.projet2.iotclient.IotTypes.EvenementCapteur;
import ci.esatic.projet2.iotclient.IotTypes.MesureCapteur;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;

/**
 * Courbes du capteur sous la vidéo.
 *
 * - Mode SESSION : la fenêtre de 6 s est centrée sur l'instant de la vidéo ; elle défile pendant la lecture.
 *   Le trait vertical au centre est « maintenant » : le pic de rotation doit y passer au moment du geste.
 * - Mode DIRECT : les 6 dernières secondes reçues du capteur, qui défilent de droite à gauche.
 *
 * Courbe orange : rotation du poignet (gy, en °/s). Courbe grise : intensité de l'accélération (m/s²).
 */
public final class GraphiqueCapteur extends Pane {

    private static final double LARGEUR_FENETRE_MS = 6000;
    private static final Color ACCENT = Color.web("#d9480f");
    private static final Color GRIS = Color.web("#9a9a9a");
    private static final Color GRILLE = Color.web("#ecebe6");

    private final Canvas toile = new Canvas(800, 130);

    // mode session
    private long[] temps = new long[0];       // déjà converti en temps vidéo
    private double[] rotation = new double[0];
    private double[] acceleration = new double[0];
    private List<EvenementCapteur> evenements = List.of();
    private long decalage;
    private long tempsVideo;
    private double echelleRotation = 200;
    private double echelleAcceleration = 20;

    // mode direct
    private boolean direct;
    private final Queue<MesureCapteur> arrivees = new ConcurrentLinkedQueue<>();
    private final Deque<MesureCapteur> tamponDirect = new ArrayDeque<>();
    private final AnimationTimer boucleDirect = new AnimationTimer() {
        @Override
        public void handle(long maintenant) {
            boolean nouveau = false;
            MesureCapteur m;
            while ((m = arrivees.poll()) != null) {
                tamponDirect.addLast(m);
                nouveau = true;
            }
            if (!tamponDirect.isEmpty()) {
                long dernier = tamponDirect.peekLast().tMs();
                while (!tamponDirect.isEmpty() && tamponDirect.peekFirst().tMs() < dernier - LARGEUR_FENETRE_MS) {
                    tamponDirect.removeFirst();
                }
            }
            if (nouveau) {
                dessiner();
            }
        }
    };

    public GraphiqueCapteur() {
        getChildren().add(toile);
        setPrefSize(toile.getWidth(), toile.getHeight());
        setMinHeight(toile.getHeight());
        dessiner();
    }

    // ================================================================ mode session

    /** Affiche une session enregistrée, alignée sur la vidéo par le décalage. */
    public void afficherSession(DonneesSession donnees, long decalageMs) {
        quitterDirect();
        List<MesureCapteur> m = donnees.mesures();
        temps = new long[m.size()];
        rotation = new double[m.size()];
        acceleration = new double[m.size()];
        double maxRot = 200;
        double maxAcc = 20;
        for (int i = 0; i < m.size(); i++) {
            temps[i] = m.get(i).tMs(); // temps capteur ; converti à l'affichage avec le décalage
            rotation[i] = m.get(i).gy();
            acceleration[i] = m.get(i).normeAcceleration();
            maxRot = Math.max(maxRot, Math.abs(rotation[i]));
            maxAcc = Math.max(maxAcc, acceleration[i]);
        }
        echelleRotation = maxRot * 1.1;
        echelleAcceleration = maxAcc * 1.1;
        evenements = donnees.evenements();
        decalage = decalageMs;
        dessiner();
    }

    public void setDecalage(long decalageMs) {
        decalage = decalageMs;
        dessiner();
    }

    /** À appeler à chaque image de la vidéo. */
    public void setTempsVideo(long tMs) {
        if (tempsVideo != tMs) {
            tempsVideo = tMs;
            if (!direct) {
                dessiner();
            }
        }
    }

    public void vider() {
        temps = new long[0];
        rotation = new double[0];
        acceleration = new double[0];
        evenements = List.of();
        dessiner();
    }

    // ================================================================ mode direct

    public void passerEnDirect() {
        direct = true;
        tamponDirect.clear();
        arrivees.clear();
        echelleRotation = 800;
        echelleAcceleration = 30;
        boucleDirect.start();
        dessiner();
    }

    public void quitterDirect() {
        direct = false;
        boucleDirect.stop();
        dessiner();
    }

    public boolean estEnDirect() {
        return direct;
    }

    /** Peut être appelé depuis n'importe quel thread. */
    public void recevoir(MesureCapteur m) {
        if (direct) {
            arrivees.add(m);
        }
    }

    // ================================================================ dessin

    private void dessiner() {
        GraphicsContext g = toile.getGraphicsContext2D();
        double w = toile.getWidth();
        double h = toile.getHeight();
        g.setFill(Color.WHITE);
        g.fillRoundRect(0, 0, w, h, 10, 10);
        g.setStroke(GRILLE);
        g.setLineWidth(1);
        g.strokeLine(0, h / 2, w, h / 2);

        long debut;
        if (direct) {
            long dernier = tamponDirect.isEmpty() ? 0 : tamponDirect.peekLast().tMs();
            debut = (long) (dernier - LARGEUR_FENETRE_MS);
            dessinerDirect(g, debut, w, h);
        } else {
            debut = (long) (tempsVideo - LARGEUR_FENETRE_MS / 2);
            dessinerSession(g, debut, w, h);
            g.setStroke(Color.web("#1f1f1f"));
            g.setLineWidth(1.5);
            g.strokeLine(w / 2, 0, w / 2, h); // « maintenant »
        }
        legende(g, w);
    }

    private void dessinerSession(GraphicsContext g, long debut, double w, double h) {
        if (temps.length == 0) {
            message(g, "Aucune session capteur associée à cette vidéo.", w, h);
            return;
        }
        long fin = (long) (debut + LARGEUR_FENETRE_MS);
        long debutCapteur = Recalage.versTempsCapteur(debut, decalage);
        long finCapteur = Recalage.versTempsCapteur(fin, decalage);
        int i0 = Math.max(0, premierIndexApres(debutCapteur) - 1);
        int i1 = Math.min(temps.length - 1, premierIndexApres(finCapteur));

        courbe(g, i0, i1, acceleration, echelleAcceleration, true, GRIS, 1.2, debut, w, h);
        courbe(g, i0, i1, rotation, echelleRotation, false, ACCENT, 2, debut, w, h);

        for (EvenementCapteur ev : evenements) {
            double x = (Recalage.versTempsVideo(ev.tMs(), decalage) - debut) / LARGEUR_FENETRE_MS * w;
            if (x >= 0 && x <= w) {
                g.setStroke(ev.estBouton() ? Color.web("#4a4a4a") : Color.web("#e0a800"));
                g.setLineWidth(1);
                g.setLineDashes(3, 3);
                g.strokeLine(x, 18, x, h);
                g.setLineDashes((double[]) null);
                g.setFill(g.getStroke());
                g.setFont(Font.font(10));
                g.fillText(ev.estBouton() ? "bouton" : "flash", x + 3, h - 6);
            }
        }

        // valeur à l'instant affiché
        int ic = premierIndexApres(Recalage.versTempsCapteur(tempsVideo, decalage));
        if (ic >= 0 && ic < temps.length) {
            g.setFill(ACCENT);
            g.setFont(Font.font(11));
            g.fillText(String.format(Locale.FRANCE, "%.0f °/s", rotation[ic]), w / 2 + 6, 30);
        }
    }

    private void courbe(GraphicsContext g, int i0, int i1, double[] valeurs, double echelle, boolean positive,
            Color couleur, double epaisseur, long debut, double w, double h) {
        if (i1 <= i0) {
            return;
        }
        g.setStroke(couleur);
        g.setLineWidth(epaisseur);
        g.setLineJoin(StrokeLineJoin.ROUND);
        g.beginPath();
        for (int i = i0; i <= i1; i++) {
            double x = (Recalage.versTempsVideo(temps[i], decalage) - debut) / LARGEUR_FENETRE_MS * w;
            double y = positive ? h - 8 - valeurs[i] / echelle * (h - 26) : h / 2 - valeurs[i] / echelle * (h / 2 - 14);
            if (i == i0) {
                g.moveTo(x, y);
            } else {
                g.lineTo(x, y);
            }
        }
        g.stroke();
    }

    private void dessinerDirect(GraphicsContext g, long debut, double w, double h) {
        if (tamponDirect.isEmpty()) {
            message(g, "En attente des mesures du capteur…", w, h);
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean accel = passe == 0;
            g.setStroke(accel ? GRIS : ACCENT);
            g.setLineWidth(accel ? 1.2 : 2);
            g.beginPath();
            boolean premier = true;
            for (MesureCapteur m : tamponDirect) {
                double x = (m.tMs() - debut) / LARGEUR_FENETRE_MS * w;
                double y = accel
                        ? h - 8 - m.normeAcceleration() / echelleAcceleration * (h - 26)
                        : h / 2 - m.gy() / echelleRotation * (h / 2 - 14);
                if (premier) {
                    g.moveTo(x, y);
                    premier = false;
                } else {
                    g.lineTo(x, y);
                }
            }
            g.stroke();
        }
        g.setFill(Color.web("#b42318"));
        g.fillOval(w - 16, 8, 8, 8);
    }

    private static void legende(GraphicsContext g, double w) {
        g.setFont(Font.font(11));
        g.setFill(ACCENT);
        g.fillText("Rotation du poignet (°/s)", 10, 15);
        g.setFill(GRIS);
        g.fillText("Accélération (m/s²)", 170, 15);
    }

    private static void message(GraphicsContext g, String texte, double w, double h) {
        g.setFill(Color.web("#6b6b6b"));
        g.setFont(Font.font(12));
        g.fillText(texte, 10, h / 2 + 20);
    }

    /** Premier indice i tel que temps[i] >= t (recherche dichotomique). */
    private int premierIndexApres(long t) {
        int bas = 0;
        int haut = temps.length;
        while (bas < haut) {
            int milieu = (bas + haut) >>> 1;
            if (temps[milieu] < t) {
                bas = milieu + 1;
            } else {
                haut = milieu;
            }
        }
        return bas;
    }

    public void arreter() {
        boucleDirect.stop();
    }
}
