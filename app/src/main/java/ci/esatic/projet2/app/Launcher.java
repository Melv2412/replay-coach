package ci.esatic.projet2.app;

/**
 * Point d'entrée.
 * Il ne doit PAS hériter de javafx.application.Application : c'est ce qui permet
 * de lancer l'application depuis un IDE (VS Code, Eclipse) sans configurer le module path.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
