package pharmalink.app.features.auth.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Decrit la reponse du login admin avant ou apres validation TOTP.
public class AdminLoginResponse {

    // Token final (aprÃ¨s TOTP validÃ©)
    private String token;

    // Token temporaire (aprÃ¨s Ã©tape 1 seulement)
    private String tempToken;

    // Indique si c'est le premier login â†’ rediriger vers setup-totp
    private boolean firstLogin;

    // Infos admin
    private String email;
    private String nom;
    private String prenom;
    private String role;
}
