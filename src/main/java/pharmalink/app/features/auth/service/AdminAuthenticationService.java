package pharmalink.app.features.auth.service;

import pharmalink.app.features.auth.dto.AdminLoginRequest;
import pharmalink.app.features.auth.dto.AdminLoginResponse;
import pharmalink.app.features.auth.dto.QrCodeRequest;
import pharmalink.app.features.auth.dto.QrCodeResponse;
import pharmalink.app.features.auth.dto.TotpVerifyRequest;

// Definit le contrat des flux d'authentification reserves a l'administrateur.
public interface AdminAuthenticationService {
    // Ã‰tape 1 â€” vÃ©rifie email + password â†’ retourne tempToken
    AdminLoginResponse login(AdminLoginRequest request);
    // Ã‰tape 2 â€” vÃ©rifie TOTP â†’ retourne finalToken
    AdminLoginResponse verifyTotp(TotpVerifyRequest request);
    // Setup initial â€” retourne QR code URL pour Google Authenticator
    QrCodeResponse getQrCode(QrCodeRequest request);        // â† ajouter
}

