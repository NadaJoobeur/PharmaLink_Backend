package pharmalink.app.modules.auth.dto;

public final class PasswordRules {

    private PasswordRules() {
    }

    public static final String REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&._\\-#])[A-Za-z\\d@$!%*?&._\\-#]{8,}$";

    public static final String MESSAGE =
            "Password must be at least 8 chars and include upper, lower, number and special char @$!%*?&._-#";
}
