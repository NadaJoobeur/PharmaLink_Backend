package pharmalink.app.modules.auth.service;

import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.dto.RegisterRequest;
import pharmalink.app.modules.auth.mapper.AuthMapper;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.model.Utilisateur;
import pharmalink.app.modules.auth.repo.UtilisateurRepository;
import pharmalink.app.shared.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pharmalink.app.modules.admin.model.Admin;
import pharmalink.app.modules.admin.repo.AdminRepository;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.shared.util.TotpUtil;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final AuthMapper authMapper;
    private final AdminRepository adminRepository;
    private final TotpUtil totpUtil;

        @Override
    public AuthResponse login(LoginRequest request) {

        // Cette méthode authentifie les credentials puis choisit le flow selon le rôle de l'utilisateur.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

        if (utilisateur.getRole() == Role.ADMIN) {
            return buildAdminStepOneResponse(utilisateur.getEmail());
        }

        String token = jwtUtil.generateToken(
                utilisateur.getEmail(),
                utilisateur.getRole().name()
        );

        return authMapper.toAuthResponse(utilisateur, token);
    }

    
    // Cette méthode prépare la première étape du login admin avec tempToken et éventuel setup TOTP.
    private AuthResponse buildAdminStepOneResponse(String email) {
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        boolean firstLogin = (admin.getTotpSecret() == null || admin.getTotpSecret().isBlank());

        if (firstLogin) {
            String secret = totpUtil.generateSecret();
            admin.setTotpSecret(secret);
            adminRepository.save(admin);
        }

        String tempToken = jwtUtil.generateTempToken(admin.getEmail());

        return AuthResponse.builder()
                .tempToken(tempToken)
                .firstLogin(firstLogin)
                .email(admin.getEmail())
                .nom(admin.getNom())
                .prenom(admin.getPrenom())
                .role(admin.getRole().name())
                .build();
    }


    @Override
    public AuthResponse register(RegisterRequest request) {

        // 1. Vérifier si l'email est déjà utilisé
        if (utilisateurRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email déjà utilisé : " + request.getEmail());
        }

        // 2. La création concrète est déléguée aux sous-features
        //    (Patient, Pharmacien...) — ici on lève une exception par défaut
        throw new UnsupportedOperationException(
            "Utilise le register spécifique à chaque feature (PatientService, etc.)"
        );
    }
}