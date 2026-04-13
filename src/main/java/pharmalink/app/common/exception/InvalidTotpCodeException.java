package pharmalink.app.common.exception;

// Signale qu'un code TOTP fourni n'est pas valide.
public class InvalidTotpCodeException extends RuntimeException {

// Construit l'exception avec le message metier associe.
    public InvalidTotpCodeException(String message) {
        super(message);
    }
}
