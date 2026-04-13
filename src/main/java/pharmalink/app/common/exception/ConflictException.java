package pharmalink.app.common.exception;

// Signale qu'une operation entre en conflit avec l'etat courant des donnees.
public class ConflictException extends RuntimeException {

// Construit l'exception avec le message metier associe.
    public ConflictException(String message) {
        super(message);
    }
}
