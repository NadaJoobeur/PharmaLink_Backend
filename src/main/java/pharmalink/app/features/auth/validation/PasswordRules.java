package pharmalink.app.features.auth.validation;

// Centralise les regles de complexite du mot de passe utilisees par les DTOs.
public final class PasswordRules {

// Empeche l'instanciation d'une classe utilitaire purement statique.
    private PasswordRules() {
    }

    public static final String REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&._\\-#])[A-Za-z\\d@$!%*?&._\\-#]{8,}$";

    public static final String MESSAGE =
            "Password must be at least 8 chars and include upper, lower, number and special char @$!%*?&._-#";
}
