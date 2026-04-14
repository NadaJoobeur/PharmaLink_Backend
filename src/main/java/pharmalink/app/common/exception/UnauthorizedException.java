package pharmalink.app.common.exception;

// Signale qu'une action necessite une authentification ou une autorisation valide.
public class UnauthorizedException extends RuntimeException {

// Construit l'exception avec le message metier associe.
    public UnauthorizedException(String message) {
        super(message);
    }
}
