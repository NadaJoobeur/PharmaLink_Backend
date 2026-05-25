package pharmalink.app.features.auth.service;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Admin;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.AdminRepository;
import pharmalink.app.domain.comptes.repository.PatientRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.features.auth.config.AuthProperties;
import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.CurrentUserResponse;
import pharmalink.app.features.auth.dto.ForgotPasswordRequest;
import pharmalink.app.features.auth.dto.LoginRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.auth.dto.PatientRegisterRequest;
import pharmalink.app.features.auth.dto.ResetPasswordRequest;
import pharmalink.app.features.auth.mapper.AuthMapper;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.mail.EmailService;
import pharmalink.app.shared.totp.TotpUtil;

@Service
@RequiredArgsConstructor
// Implemente le login, le contexte utilisateur courant et les operations liees au compte.
public class AuthServiceImpl implements AuthService {

    private static final String FORGOT_PASSWORD_SUCCESS_MESSAGE =
            "Si un compte existe pour cet e-mail, un lien de reinitialisation a ete envoye.";
    private static final String FORGOT_PASSWORD_EMAIL_NOT_FOUND_MESSAGE =
            "Aucun compte n'est associe a cette adresse e-mail.";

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
        } catch (LockedException ex) {
            throw new UnauthorizedException("Account is suspended.");
        } catch (DisabledException ex) {
            throw new UnauthorizedException("Account is inactive.");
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

    @Override
    @Transactional(readOnly = true)
    // Charge les informations du compte actuellement connecte.
    public CurrentUserResponse getCurrentUser(String email) {
        String normalizedEmail = normalizeEmail(email);

        Utilisateur utilisateur = utilisateurRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found."));

        return authMapper.toCurrentUserResponse(utilisateur);
    }

    @Override
    // Retourne une reponse simple de deconnexion cote API.
    public MessageResponse logout() {
        return new MessageResponse("Deconnexion effectuee avec succes.");
    }
        // Concatène numéro bâtiment et rue.
    private String composePatientAddress(String buildingNumber, String street) {
        String normalizedBuildingNumber = trimToEmpty(buildingNumber);
        String normalizedStreet = trimToEmpty(street);

        if (normalizedBuildingNumber.isBlank()) {
            return normalizedStreet;
        }

        return normalizedBuildingNumber + " " + normalizedStreet;
    }

    // Nettoie une chaîne nullable.
    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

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

        @Override
    @Transactional
    // Crée un patient et compose son adresse finale.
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

        patient.setAddress(composePatientAddress(request.getBuildingNumber(), request.getStreet()));
        patient.setCity(request.getCity().trim());
        patient.setPostalCode(request.getPostalCode().trim());

        patientRepository.save(patient);

        return new MessageResponse("Patient account created successfully. You can now log in.");
    }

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

    @Override
    @Transactional
    // Genere un token de reset et envoie le lien associe si le compte existe.
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        Utilisateur utilisateur = utilisateurRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadRequestException(FORGOT_PASSWORD_EMAIL_NOT_FOUND_MESSAGE));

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

        return new MessageResponse(FORGOT_PASSWORD_SUCCESS_MESSAGE);
    }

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

    // Normalise l'email pour eviter les problemes de casse et d'espaces.
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    // Verifie que les deux mots de passe fournis sont identiques.
    private void validateMatchingPasswords(String password, String confirmPassword, String message) {
        if (password == null || !password.equals(confirmPassword)) {
            throw new BadRequestException(message);
        }
    }

    // Indique si une date d'expiration est absente ou deja depassee.
    private boolean isExpired(LocalDateTime expiration) {
        return expiration == null || expiration.isBefore(LocalDateTime.now());
    }

    // Genere un token aleatoire pour les operations ponctuelles sur le compte.
    private String newToken() {
        return UUID.randomUUID().toString();
    }

    // Ajoute le token en parametre a une URL frontend donnee.
    private String appendToken(String baseUrl, String token) {
        if (baseUrl.contains("?")) {
            return baseUrl + "&token=" + token;
        }
        return baseUrl + "?token=" + token;
    }
}
