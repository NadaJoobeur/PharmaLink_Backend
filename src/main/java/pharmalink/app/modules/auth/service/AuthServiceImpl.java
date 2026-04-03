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

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final AuthMapper authMapper;

    @Override
    public AuthResponse login(LoginRequest request) {

        // 1. Spring Security vérifie email + password
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        // 2. Charger l'utilisateur depuis la base
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(request.getEmail())
                .orElseThrow();

        // 3. Générer le JWT
        String token = jwtUtil.generateToken(
                utilisateur.getEmail(),
                utilisateur.getRole().name()
        );

        // 4. Mapper vers DTO via AuthMapper 
        return authMapper.toAuthResponse(utilisateur, token);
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