package ci.esatic.projet2.app;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.application.Platform;

/**
 * Exécute le travail lent (base de données, fichiers) en arrière-plan, puis revient sur le thread JavaFX.
 *
 * Un seul thread de travail : les accès à la base sont donc faits l'un après l'autre, dans l'ordre.
 * L'interface reste fluide pendant ce temps.
 */
public final class Taches implements AutoCloseable {

    private final ExecutorService executeur = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "travail-arriere-plan");
        t.setDaemon(true);
        return t;
    });
    private final Consumer<Throwable> erreurParDefaut;

    public Taches(Consumer<Throwable> erreurParDefaut) {
        this.erreurParDefaut = erreurParDefaut;
    }

    /** Lance un travail ; quandFini est appelé sur le thread JavaFX avec le résultat. */
    public <T> void lancer(Supplier<T> travail, Consumer<T> quandFini) {
        lancer(travail, quandFini, erreurParDefaut);
    }

    public <T> void lancer(Supplier<T> travail, Consumer<T> quandFini, Consumer<Throwable> quandErreur) {
        executeur.execute(() -> {
            try {
                T resultat = travail.get();
                Platform.runLater(() -> quandFini.accept(resultat));
            } catch (RuntimeException e) {
                Platform.runLater(() -> quandErreur.accept(e));
            }
        });
    }

    /** Travail sans résultat. */
    public void lancer(Runnable travail) {
        lancer(() -> {
            travail.run();
            return null;
        }, r -> { });
    }

    @Override
    public void close() {
        executeur.shutdown();
    }
}
