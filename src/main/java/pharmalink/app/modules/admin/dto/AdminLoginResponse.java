package pharmalink.app.modules.admin.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AdminLoginResponse {

    // Token final (après TOTP validé)
    private String token;

    // Token temporaire (après étape 1 seulement)
    private String tempToken;

    // Indique si c'est le premier login → rediriger vers setup-totp
    private boolean firstLogin;

    // Infos admin
    private String email;
    private String nom;
    private String prenom;
    private String role;
}