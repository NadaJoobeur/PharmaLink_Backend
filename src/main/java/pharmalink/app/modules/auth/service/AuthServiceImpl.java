package pharmalink.app.modules.auth.service;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.modules.admin.model.Admin;
import pharmalink.app.modules.admin.repo.AdminRepository;
import pharmalink.app.modules.auth.config.AuthProperties;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.dto.ForgotPasswordRequest;
import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.dto.MessageResponse;
import pharmalink.app.modules.auth.dto.PatientRegisterRequest;
import pharmalink.app.modules.auth.dto.ResetPasswordRequest;
import pharmalink.app.modules.auth.mapper.AuthMapper;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.modules.auth.model.StatutUtilisateur;
import pharmalink.app.modules.auth.model.Utilisateur;
import pharmalink.app.modules.auth.repo.UtilisateurRepository;
import pharmalink.app.modules.patient.model.Patient;
import pharmalink.app.modules.patient.repo.PatientRepository;
import pharmalink.app.shared.exception.BadRequestException;
import pharmalink.app.shared.exception.ConflictException;
import pharmalink.app.shared.exception.UnauthorizedException;
import pharmalink.app.shared.service.EmailService;
import pharmalink.app.shared.util.JwtUtil;
import pharmalink.app.shared.util.TotpUtil;
import pharmalink.app.modules.assistant.model.Assistant;


/**
 * Ce service gère l’authentification et les opérations liées au compte utilisateur.
 * Il contient le login, l’inscription patient, la vérification email et la réinitialisation du mot de passe.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String GENERIC_FORGOT_PASSWORD_MESSAGE =
            "If an account exists for this email, a reset link has been sent.";

    private final UtilisateurRepository utilisateurRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final AuthMapper authMapper;
    private final AdminRepository adminRepository;
    private final TotpUtil totpUtil;
    private final EmailService emailService;
    private final AuthProperties authProperties;

    /**
     * Cette méthode authentifie l’utilisateur avec son email et mot de passe.
     * Si l’utilisateur est admin, elle déclenche le flow TOTP, sinon elle renvoie le token final.
     */
    @Override
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()
                    )
            );
        } catch (DisabledException ex) {
            throw new UnauthorizedException("Account is not active.");
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException("Invalid email or password.");
        } catch (AuthenticationServiceException ex) {
            throw new UnauthorizedException("Authentication is currently unavailable.");
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Authentication failed.");
        }

        if (utilisateur.getRole() == Role.ADMIN) {
            return buildAdminStepOneResponse(utilisateur.getEmail());
        }

        String token;

        if (utilisateur instanceof Assistant assistant) {
            token = jwtUtil.generateToken(
                    utilisateur.getEmail(),
                    utilisateur.getRole().name(),
                    assistant.getPermissions(),
                    Boolean.TRUE.equals(request.getRememberMe())
            );
        } else {
            token = jwtUtil.generateToken(
                    utilisateur.getEmail(),
                    utilisateur.getRole().name(),
                    Boolean.TRUE.equals(request.getRememberMe())
            );
        }

        return authMapper.toAuthResponse(utilisateur, token);

    }

    /**
     * Cette méthode prépare la première étape du login admin.
     * Elle initialise le secret TOTP si besoin et retourne un token temporaire.
     */
    private AuthResponse buildAdminStepOneResponse(String email) {
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));

        boolean firstLogin = admin.getTotpSecret() == null || admin.getTotpSecret().isBlank();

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

    /**
     * Cette méthode crée un compte patient après validation des mots de passe.
     * Elle vérifie aussi que l’email n’est pas déjà utilisé.
     */
    @Override
    @Transactional
    public MessageResponse registerPatient(PatientRegisterRequest request) {
        validateMatchingPasswords(
                request.getPassword(),
                request.getConfirmPassword(),
                "confirmPassword must match password"
        );

        String normalizedEmail = normalizeEmail(request.getEmail());

        if (utilisateurRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account already exists with this email.");
        }

        Patient patient = new Patient(
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                request.getLastName().trim(),
                request.getFirstName().trim(),
                request.getPhone().trim(),
                request.getLatitude(),
                request.getLongitude()
        );

        patientRepository.save(patient);

        return new MessageResponse("Patient account created successfully. You can now log in.");
    }

    /**
     * Cette méthode active le compte utilisateur à partir du token de vérification email.
     * Elle supprime le token une fois la vérification réussie.
     */
    @Override
    @Transactional
    public MessageResponse verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new BadRequestException("Verification token is required.");
        }

        Utilisateur utilisateur = utilisateurRepository.findByEmailVerificationToken(token)
                .orElseThrow(() -> new BadRequestException("Invalid verification token."));

        if (isExpired(utilisateur.getEmailVerificationTokenExpiresAt())) {
            throw new BadRequestException("Verification token has expired.");
        }

        utilisateur.setStatut(StatutUtilisateur.ACTIF);
        utilisateur.setEmailVerificationToken(null);
        utilisateur.setEmailVerificationTokenExpiresAt(null);

        utilisateurRepository.save(utilisateur);

        return new MessageResponse("Account verified successfully. You can now log in.");
    }

    /**
     * Cette méthode génère un token de réinitialisation si le compte existe.
     * Elle envoie ensuite le lien de reset par email.
     */
    @Override
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        utilisateurRepository.findByEmail(normalizedEmail).ifPresent(utilisateur -> {
            String resetToken = newToken();
            utilisateur.setPasswordResetToken(resetToken);
            utilisateur.setPasswordResetTokenExpiresAt(
                    LocalDateTime.now().plusMinutes(authProperties.getPasswordResetExpirationMinutes())
            );

            utilisateurRepository.save(utilisateur);

            String resetLink = appendToken(authProperties.getFrontendResetPasswordUrl(), resetToken);
            emailService.sendPasswordResetEmail(
                    utilisateur.getEmail(),
                    authProperties.getMailFrom(),
                    resetLink
            );
        });

        return new MessageResponse(GENERIC_FORGOT_PASSWORD_MESSAGE);
    }

    /**
     * Cette méthode change le mot de passe à partir d’un token de reset valide.
     * Elle invalide le token juste après la mise à jour.
     */
    @Override
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        validateMatchingPasswords(
                request.getNewPassword(),
                request.getConfirmPassword(),
                "confirmPassword must match newPassword"
        );

        Utilisateur utilisateur = utilisateurRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new BadRequestException("Invalid reset password token."));

        if (isExpired(utilisateur.getPasswordResetTokenExpiresAt())) {
            throw new BadRequestException("Reset password token has expired.");
        }

        utilisateur.setPassword(passwordEncoder.encode(request.getNewPassword()));
        utilisateur.setPasswordResetToken(null);
        utilisateur.setPasswordResetTokenExpiresAt(null);

        utilisateurRepository.save(utilisateur);

        return new MessageResponse("Password has been reset successfully.");
    }

    /**
     * Cette méthode nettoie l’email pour éviter les problèmes de casse ou d’espaces.
     * Elle renvoie toujours une version trim et en minuscules.
     */
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    /**
     * Cette méthode vérifie que les deux mots de passe sont identiques.
     * Elle lève une erreur si la confirmation ne correspond pas.
     */
    private void validateMatchingPasswords(String password, String confirmPassword, String message) {
        if (password == null || !password.equals(confirmPassword)) {
            throw new BadRequestException(message);
        }
    }

    /**
     * Cette méthode vérifie si une date d’expiration est dépassée.
     * Elle considère aussi null comme expiré.
     */
    private boolean isExpired(LocalDateTime expiration) {
        return expiration == null || expiration.isBefore(LocalDateTime.now());
    }

    /**
     * Cette méthode génère un token unique aléatoire.
     * Il est utilisé pour les opérations de vérification ou de reset.
     */
    private String newToken() {
        return UUID.randomUUID().toString();
    }

    /**
     * Cette méthode ajoute le token à une URL frontend.
     * Elle gère les cas avec ou sans paramètres déjà présents.
     */
    private String appendToken(String baseUrl, String token) {
        if (baseUrl.contains("?")) {
            return baseUrl + "&token=" + token;
        }
        return baseUrl + "?token=" + token;
    }
}
