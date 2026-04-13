package pharmalink.app.features.auth.dto;

import lombok.Builder;
import lombok.Getter;

@Getter @Builder
// Retourne les informations necessaires a l'enrolement TOTP de l'administrateur.
public class QrCodeResponse {
    // URL otpauth standard utilisÃ©e par Google Authenticator
    private String otpauthUrl;

    // Secret affichÃ© aussi en fallback manuel
    private String totpSecret;
}
