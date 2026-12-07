package ci.esatic.projet2.persistence;

/** Erreur d'accès à la base ou aux fichiers JSON (exception non vérifiée). */
public class PersistenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
