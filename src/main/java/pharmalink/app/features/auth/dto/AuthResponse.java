package pharmalink.app.features.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
// Represente la reponse unifiee du login pour les utilisateurs de l'application.
public class AuthResponse {

    // Token final pour les utilisateurs non admin aprÃ¨s login complet.
    private String token;

    // Token temporaire pour l'Ã©tape 1 du login admin avant validation TOTP.
    private String tempToken;

    // Indique si l'admin est en premier login pour lancer le setup TOTP.
    private boolean firstLogin;

    // Informations renvoyÃ©es au frontend aprÃ¨s authentification.
    private String role;
    private String nom;
    private String prenom;
    private String email;

    // Rempli seulement pour l'assistant.
    private Set<String> permissions;
}
