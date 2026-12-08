package ci.esatic.projet2.iotclient;

/** Le service IoT ne répond pas, ou a refusé la demande. L'application doit continuer sans lui. */
public class IotIndisponibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public IotIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
