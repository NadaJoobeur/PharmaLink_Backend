package pharmalink.app.modules.admin.service;

import pharmalink.app.modules.admin.dto.AdminLoginRequest;
import pharmalink.app.modules.admin.dto.AdminLoginResponse;
import pharmalink.app.modules.admin.dto.QrCodeRequest;
import pharmalink.app.modules.admin.dto.QrCodeResponse;
import pharmalink.app.modules.admin.dto.TotpVerifyRequest;

public interface AdminService {
    // Étape 1 — vérifie email + password → retourne tempToken
    AdminLoginResponse login(AdminLoginRequest request);
    // Étape 2 — vérifie TOTP → retourne finalToken
    AdminLoginResponse verifyTotp(TotpVerifyRequest request);
    // Setup initial — retourne QR code URL pour Google Authenticator
    QrCodeResponse getQrCode(QrCodeRequest request);        // ← ajouter
}

