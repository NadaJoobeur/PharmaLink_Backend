package pharmalink.app.common.exception;

// Signale qu'un administrateur attendu est introuvable.
public class AdminNotFoundException extends RuntimeException {

    public AdminNotFoundException(String message) {
        super(message);
    }
}
