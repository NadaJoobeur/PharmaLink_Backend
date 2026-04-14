package pharmalink.app.common.exception;

// Signale qu'une requete utilisateur est invalide cote metier.
public class BadRequestException extends RuntimeException {

// Construit l'exception avec le message d'erreur a retourner.
    public BadRequestException(String message) {
        super(message);
    }
}
