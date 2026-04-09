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

import pharmalink.app.modules.auth.config.AuthProperties;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.dto.ForgotPasswordRequest;
import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.dto.MessageResponse;
import pharmalink.app.modules.auth.dto.PatientRegisterRequest;
import pharmalink.app.modules.auth.dto.ResetPasswordRequest;
import pharmalink.app.modules.auth.mapper.AuthMapper;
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
    private final EmailService emailService;
    private final AuthProperties authProperties;

    /**
     * Authenticates a user and returns a signed JWT.
     */
    @Override
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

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

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        String token = jwtUtil.generateToken(
                utilisateur.getEmail(),
                utilisateur.getRole().name(),
                Boolean.TRUE.equals(request.getRememberMe())
        );

        return authMapper.toAuthResponse(utilisateur, token);
    }

    /**
     * Registers a patient and sends an account verification email.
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

        Patient savedPatient = patientRepository.save(patient);

        return new MessageResponse("Patient account created successfully. You can now log in.");
    }

    /**
     * Verifies a user account from verification token.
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
     * Sends a reset password email for an existing account.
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
     * Resets password for any user account with a valid reset token.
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

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    private void validateMatchingPasswords(String password, String confirmPassword, String message) {
        if (password == null || !password.equals(confirmPassword)) {
            throw new BadRequestException(message);
        }
    }

    private boolean isExpired(LocalDateTime expiration) {
        return expiration == null || expiration.isBefore(LocalDateTime.now());
    }

    private String newToken() {
        return UUID.randomUUID().toString();
    }

    private String appendToken(String baseUrl, String token) {
        if (baseUrl.contains("?")) {
            return baseUrl + "&token=" + token;
        }
        return baseUrl + "?token=" + token;
    }
}