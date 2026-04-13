package pharmalink.app.features.auth.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
// Transporte le token temporaire utilise pour recuperer les donnees du QR code TOTP.
public class QrCodeRequest {
    private String tempToken;
}
