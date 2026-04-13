package pharmalink.app.common.exception;

// Signale qu'un token temporaire ne peut pas etre utilise.
public class InvalidTempTokenException extends RuntimeException {

// Construit l'exception avec le message metier associe.
    public InvalidTempTokenException(String message) {
        super(message);
    }
}
