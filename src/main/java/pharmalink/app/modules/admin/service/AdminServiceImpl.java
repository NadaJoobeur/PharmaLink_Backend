package pharmalink.app.modules.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import pharmalink.app.modules.admin.dto.*;
import pharmalink.app.modules.admin.model.Admin;
import pharmalink.app.modules.admin.repo.AdminRepository;
import pharmalink.app.shared.util.JwtUtil;
import pharmalink.app.shared.util.TotpUtil;



@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final AdminRepository       adminRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil               jwtUtil;
    private final TotpUtil              totpUtil;

    // ── Étape 1 : email + password ────────────────────────
    @Override
    public AdminLoginResponse login(AdminLoginRequest request) {

        // 1. Vérifier les credentials via Spring Security
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        // 2. Charger l'admin
        Admin admin = adminRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        // 3. Premier login → générer et sauvegarder le secret TOTP
        boolean firstLogin = (admin.getTotpSecret() == null);

        if (firstLogin) {
            String secret = totpUtil.generateSecret();
            admin.setTotpSecret(secret);
            adminRepository.save(admin);
        }

        // 4. Générer le tempToken (pas le token final)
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

    // ── Étape 2 : validation TOTP → token final ───────────
    @Override
    public AdminLoginResponse verifyTotp(TotpVerifyRequest request) {

        // 1. Valider le tempToken
        String tempToken = request.getTempToken();
        String email     = jwtUtil.extractEmail(tempToken);

        if (!jwtUtil.isTokenValid(tempToken, email)) {
            throw new RuntimeException("Token temporaire invalide ou expiré");
        }

        if (!jwtUtil.isTempToken(tempToken)) {
            throw new RuntimeException("Token non autorisé pour cette opération");
        }

        // 2. Charger l'admin
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        // 3. Valider le code TOTP
        if (!totpUtil.validateCode(admin.getTotpSecret(), Integer.parseInt(request.getTotpCode()))) {
                throw new RuntimeException("Code TOTP invalide");
        }


        // 4. Générer le token final avec accès complet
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

    // ── QR Code : reconstruit depuis secret stocké ────────
    @Override
        public QrCodeResponse getQrCode(QrCodeRequest request) {

        // 1. Valider le tempToken
        String tempToken = request.getTempToken();
        String email = jwtUtil.extractEmail(tempToken);

        if (!jwtUtil.isTokenValid(tempToken, email)) {
                throw new RuntimeException("Token temporaire invalide ou expiré");
        }

        if (!jwtUtil.isTempToken(tempToken)) {
                throw new RuntimeException("Token non autorisé pour cette opération");
        }

        // 2. Charger l'admin
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        // 3. Vérifier que le secret existe
        if (admin.getTotpSecret() == null || admin.getTotpSecret().isBlank()) {
                throw new RuntimeException("Secret TOTP non initialisé");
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