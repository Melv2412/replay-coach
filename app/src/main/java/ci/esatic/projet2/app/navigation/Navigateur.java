package ci.esatic.projet2.app.navigation;

import java.util.ArrayDeque;
import java.util.Deque;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Pile d'écrans avec transitions animées.
 * - ouvrir(e) : le nouvel écran arrive par la droite ;
 * - retour()  : l'écran courant repart vers la droite et le précédent réapparaît.
 */
public final class Navigateur {

    private static final Duration DUREE = Duration.millis(320);
    private static final double DECALAGE = 60;

    private final StackPane racine = new StackPane();
    private final Deque<Ecran> pile = new ArrayDeque<>();
    private boolean enTransition;

    public StackPane racine() {
        return racine;
    }

    public Ecran courant() {
        return pile.peek();
    }

    /** Affiche le premier écran, sans animation. */
    public void demarrer(Ecran ecran) {
        pile.push(ecran);
        racine.getChildren().setAll(ecran.vue());
        ecran.quandAffiche();
    }

    public void ouvrir(Ecran ecran) {
        if (enTransition) {
            return;
        }
        Ecran precedent = pile.peek();
        pile.push(ecran);
        Node entrant = ecran.vue();
        racine.getChildren().add(entrant);
        ecran.quandAffiche();
        animer(entrant, DECALAGE, 0, 0, 1, () -> {
            if (precedent != null) {
                racine.getChildren().remove(precedent.vue());
            }
        });
    }

    /** Revient à l'écran précédent, si l'écran courant l'accepte. */
    public void retour() {
        if (enTransition || pile.size() < 2 || !pile.peek().peutQuitter()) {
            return;
        }
        Ecran sortant = pile.pop();
        Ecran precedent = pile.peek();
        Node vuePrecedente = precedent.vue();
        vuePrecedente.setOpacity(1);
        vuePrecedente.setTranslateX(0);
        racine.getChildren().add(0, vuePrecedente);
        precedent.quandAffiche();
        animer(sortant.vue(), 0, DECALAGE, 1, 0, () -> {
            racine.getChildren().remove(sortant.vue());
            sortant.fermer();
        });
    }

    /** Vrai si tous les écrans ouverts acceptent la fermeture de l'application. */
    public boolean peutQuitter() {
        for (Ecran e : pile) {
            if (!e.peutQuitter()) {
                return false;
            }
        }
        pile.forEach(Ecran::fermer);
        return true;
    }

    private void animer(Node n, double deX, double versX, double deOpacite, double versOpacite, Runnable fin) {
        enTransition = true;
        n.setTranslateX(deX);
        n.setOpacity(deOpacite);
        TranslateTransition glisse = new TranslateTransition(DUREE, n);
        glisse.setFromX(deX);
        glisse.setToX(versX);
        glisse.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition fondu = new FadeTransition(DUREE, n);
        fondu.setFromValue(deOpacite);
        fondu.setToValue(versOpacite);
        ParallelTransition t = new ParallelTransition(glisse, fondu);
        t.setOnFinished(e -> {
            enTransition = false;
            fin.run();
        });
        t.play();
    }
}
