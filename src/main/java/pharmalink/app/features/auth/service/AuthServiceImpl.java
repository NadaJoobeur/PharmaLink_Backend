package pharmalink.app.features.auth.service;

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

import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.accounts.model.Admin;
import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.domain.accounts.model.Patient;
import pharmalink.app.domain.accounts.model.Role;
import pharmalink.app.domain.accounts.model.StatutUtilisateur;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.domain.accounts.repository.AdminRepository;
import pharmalink.app.domain.accounts.repository.PatientRepository;
import pharmalink.app.domain.accounts.repository.UtilisateurRepository;
import pharmalink.app.features.auth.config.AuthProperties;
import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.ForgotPasswordRequest;
import pharmalink.app.features.auth.dto.LoginRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.auth.dto.PatientRegisterRequest;
import pharmalink.app.features.auth.dto.ResetPasswordRequest;
import pharmalink.app.features.auth.mapper.AuthMapper;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.mail.EmailService;
import pharmalink.app.shared.totp.TotpUtil;


/**
 * Ce service gÃ¨re lâ€™authentification et les opÃ©rations liÃ©es au compte utilisateur.
 * Il contient le login, lâ€™inscription patient, la vÃ©rification email et la rÃ©initialisation du mot de passe.
 */
@Service
@RequiredArgsConstructor
// Implemente le login, l'inscription patient et les operations liees au compte.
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
     * Cette mÃ©thode authentifie lâ€™utilisateur avec son email et mot de passe.
     * Si lâ€™utilisateur est admin, elle dÃ©clenche le flow TOTP, sinon elle renvoie le token final.
     */
    @Override
// Authentifie l'utilisateur puis construit la reponse adaptee a son role.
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
     * Cette mÃ©thode prÃ©pare la premiÃ¨re Ã©tape du login admin.
     * Elle initialise le secret TOTP si besoin et retourne un token temporaire.
     */
// Prepare la premiere etape du login admin avec token temporaire et TOTP.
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
     * Cette mÃ©thode crÃ©e un compte patient aprÃ¨s validation des mots de passe.
     * Elle vÃ©rifie aussi que lâ€™email nâ€™est pas dÃ©jÃ  utilisÃ©.
     */
    @Override
    @Transactional
// Cree un compte patient apres verification des mots de passe et de l'email.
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
     * Cette mÃ©thode active le compte utilisateur Ã  partir du token de vÃ©rification email.
     * Elle supprime le token une fois la vÃ©rification rÃ©ussie.
     */
    @Override
    @Transactional
// Active le compte utilisateur apres verification du token email.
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
     * Cette mÃ©thode gÃ©nÃ¨re un token de rÃ©initialisation si le compte existe.
     * Elle envoie ensuite le lien de reset par email.
     */
    @Override
    @Transactional
// Genere un token de reset et envoie le lien associe si le compte existe.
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
     * Cette mÃ©thode change le mot de passe Ã  partir dâ€™un token de reset valide.
     * Elle invalide le token juste aprÃ¨s la mise Ã  jour.
     */
    @Override
    @Transactional
// Remplace le mot de passe quand le token de reset est encore valide.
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
     * Cette mÃ©thode nettoie lâ€™email pour Ã©viter les problÃ¨mes de casse ou dâ€™espaces.
     * Elle renvoie toujours une version trim et en minuscules.
     */
// Normalise l'email pour eviter les problemes de casse et d'espaces.
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    /**
     * Cette mÃ©thode vÃ©rifie que les deux mots de passe sont identiques.
     * Elle lÃ¨ve une erreur si la confirmation ne correspond pas.
     */
// Verifie que les deux mots de passe fournis sont identiques.
    private void validateMatchingPasswords(String password, String confirmPassword, String message) {
        if (password == null || !password.equals(confirmPassword)) {
            throw new BadRequestException(message);
        }
    }

    /**
     * Cette mÃ©thode vÃ©rifie si une date dâ€™expiration est dÃ©passÃ©e.
     * Elle considÃ¨re aussi null comme expirÃ©.
     */
// Indique si une date d'expiration est absente ou deja depassee.
    private boolean isExpired(LocalDateTime expiration) {
        return expiration == null || expiration.isBefore(LocalDateTime.now());
    }

    /**
     * Cette mÃ©thode gÃ©nÃ¨re un token unique alÃ©atoire.
     * Il est utilisÃ© pour les opÃ©rations de vÃ©rification ou de reset.
     */
// Genere un token aleatoire pour les operations ponctuelles sur le compte.
    private String newToken() {
        return UUID.randomUUID().toString();
    }

    /**
     * Cette mÃ©thode ajoute le token Ã  une URL frontend.
     * Elle gÃ¨re les cas avec ou sans paramÃ¨tres dÃ©jÃ  prÃ©sents.
     */
// Ajoute le token en parametre a une URL frontend donnee.
    private String appendToken(String baseUrl, String token) {
        if (baseUrl.contains("?")) {
            return baseUrl + "&token=" + token;
        }
        return baseUrl + "?token=" + token;
    }
}
