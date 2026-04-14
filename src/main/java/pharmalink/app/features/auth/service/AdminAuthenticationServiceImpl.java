package pharmalink.app.features.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import pharmalink.app.domain.accounts.model.Admin;
import pharmalink.app.domain.accounts.repository.AdminRepository;
import pharmalink.app.features.auth.dto.AdminLoginRequest;
import pharmalink.app.features.auth.dto.AdminLoginResponse;
import pharmalink.app.features.auth.dto.QrCodeRequest;
import pharmalink.app.features.auth.dto.QrCodeResponse;
import pharmalink.app.features.auth.dto.TotpVerifyRequest;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.totp.TotpUtil;



@Service
@RequiredArgsConstructor
// Implemente le login admin en deux temps avec generation d'un token temporaire.
public class AdminAuthenticationServiceImpl implements AdminAuthenticationService {

    private final AdminRepository       adminRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil               jwtUtil;
    private final TotpUtil              totpUtil;

    // â”€â”€ Ã‰tape 1 : email + password â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @Override
// Valide les credentials admin et retourne un tempToken avant le TOTP.
    public AdminLoginResponse login(AdminLoginRequest request) {

        // 1. VÃ©rifier les credentials via Spring Security
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        // 2. Charger l'admin
        Admin admin = adminRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        // 3. Premier login â†’ gÃ©nÃ©rer et sauvegarder le secret TOTP
        boolean firstLogin = (admin.getTotpSecret() == null);

        if (firstLogin) {
            String secret = totpUtil.generateSecret();
            admin.setTotpSecret(secret);
            adminRepository.save(admin);
        }

        // 4. GÃ©nÃ©rer le tempToken (pas le token final)
        String tempToken = jwtUtil.generateTempToken(admin.getEmail());

        return AdminLoginResponse.builder()
                .tempToken(tempToken)
                .firstLogin(firstLogin)
                .email(admin.getEmail())
                .nom(admin.getNom())
                .prenom(admin.getPrenom())
                .role(admin.getRole().name())
                .build();
        // token final = null intentionnellement ici
    }

    // â”€â”€ Ã‰tape 2 : validation TOTP â†’ token final â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @Override
// Verifie le code TOTP puis delivre le token final admin.
    public AdminLoginResponse verifyTotp(TotpVerifyRequest request) {

        // 1. Valider le tempToken
        String tempToken = request.getTempToken();
        String email     = jwtUtil.extractEmail(tempToken);

        if (!jwtUtil.isTokenValid(tempToken, email)) {
            throw new RuntimeException("Token temporaire invalide ou expirÃ©");
        }

        if (!jwtUtil.isTempToken(tempToken)) {
            throw new RuntimeException("Token non autorisÃ© pour cette opÃ©ration");
        }

        // 2. Charger l'admin
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        // 3. Valider le code TOTP
        if (!totpUtil.validateCode(admin.getTotpSecret(), Integer.parseInt(request.getTotpCode()))) {
                throw new RuntimeException("Code TOTP invalide");
        }


        // 4. GÃ©nÃ©rer le token final avec accÃ¨s complet
        String finalToken = jwtUtil.generateToken(
                admin.getEmail(),
                admin.getRole().name()
        );

        return AdminLoginResponse.builder()
                .token(finalToken)
                .firstLogin(false)
                .email(admin.getEmail())
                .nom(admin.getNom())
                .prenom(admin.getPrenom())
                .role(admin.getRole().name())
                .build();
    }

    // â”€â”€ QR Code : reconstruit depuis secret stockÃ© â”€â”€â”€â”€â”€â”€â”€â”€
    @Override
// Reconstruit les informations de setup TOTP a partir du secret stocke.
        public QrCodeResponse getQrCode(QrCodeRequest request) {

        // 1. Valider le tempToken
        String tempToken = request.getTempToken();
        String email = jwtUtil.extractEmail(tempToken);

        if (!jwtUtil.isTokenValid(tempToken, email)) {
                throw new RuntimeException("Token temporaire invalide ou expirÃ©");
        }

        if (!jwtUtil.isTempToken(tempToken)) {
                throw new RuntimeException("Token non autorisÃ© pour cette opÃ©ration");
        }

        // 2. Charger l'admin
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        // 3. VÃ©rifier que le secret existe
        if (admin.getTotpSecret() == null || admin.getTotpSecret().isBlank()) {
                throw new RuntimeException("Secret TOTP non initialisÃ©");
        }

        // 4. Construire l'URL otpauth standard
        String otpauthUrl = totpUtil.generateQrCodeUrl(
                admin.getTotpSecret(),
                admin.getEmail()
        );

        return QrCodeResponse.builder()
                .otpauthUrl(otpauthUrl)
                .totpSecret(admin.getTotpSecret())
                .build();
        }
}
