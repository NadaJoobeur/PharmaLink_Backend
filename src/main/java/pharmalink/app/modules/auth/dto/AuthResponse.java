package pharmalink.app.modules.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
public class AuthResponse {

    // Token final pour les utilisateurs non admin après login complet.
    private String token;

    // Token temporaire pour l'étape 1 du login admin avant validation TOTP.
    private String tempToken;

    // Indique si l'admin est en premier login pour lancer le setup TOTP.
    private boolean firstLogin;

    // Informations renvoyées au frontend après authentification.
    private String role;
    private String nom;
    private String prenom;
    private String email;

    // Rempli seulement pour l'assistant.
    private Set<String> permissions;
}
