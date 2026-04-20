package pharmalink.app.features.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
// Represente la reponse unifiee du login pour les utilisateurs de l'application.
public class AuthResponse {

    // Retourne le token final pour les utilisateurs non admin.
    private String token;

    // Retourne le token temporaire pour l'etape TOTP admin.
    private String tempToken;

    // Indique si l'admin est en premier login.
    private boolean firstLogin;

    // Retourne les informations de base du compte authentifie.
    private String role;
    private String nom;
    private String prenom;
    private String email;

    // Retourne les permissions uniquement pour l'assistant.
    private Set<String> permissions;

    // Retourne la pharmacie rattachee si l'utilisateur en a une.
    private Long pharmacyId;
    private String pharmacyName;
    private String onboardingRoute;
}
