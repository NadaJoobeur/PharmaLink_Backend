package pharmalink.app.common.exception;

// Signale qu'une ressource demandee n'existe pas ou plus.
public class ResourceNotFoundException extends RuntimeException {

// Construit l'exception avec le message metier associe.
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
