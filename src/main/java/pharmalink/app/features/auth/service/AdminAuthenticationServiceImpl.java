package pharmalink.app.features.auth.service;

import java.util.Locale;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Admin;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.repository.AdminRepository;
import pharmalink.app.features.auth.dto.AdminLoginRequest;
import pharmalink.app.features.auth.dto.AdminLoginResponse;
import pharmalink.app.features.auth.dto.QrCodeRequest;
import pharmalink.app.features.auth.dto.QrCodeResponse;
import pharmalink.app.features.auth.dto.TotpVerifyRequest;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.totp.TotpUtil;

@Service
@RequiredArgsConstructor
public class AdminAuthenticationServiceImpl implements AdminAuthenticationService {

    private final AdminRepository adminRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final TotpUtil totpUtil;

    @Override
    public AdminLoginResponse login(AdminLoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()
                    )
            );
        } catch (LockedException ex) {
            throw new UnauthorizedException("Admin account is suspended.");
        } catch (DisabledException ex) {
            throw new UnauthorizedException("Admin account is inactive.");
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException("Invalid email or password.");
        } catch (AuthenticationServiceException ex) {
            throw new UnauthorizedException("Authentication is currently unavailable.");
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Authentication failed.");
        }

        Admin admin = loadActiveAdmin(normalizedEmail);

        boolean firstLogin = admin.getTotpSecret() == null || admin.getTotpSecret().isBlank();

        if (firstLogin) {
            String secret = totpUtil.generateSecret();
            admin.setTotpSecret(secret);
            adminRepository.save(admin);
        }

        String tempToken = jwtUtil.generateTempToken(admin.getEmail());

        return AdminLoginResponse.builder()
                .tempToken(tempToken)
                .firstLogin(firstLogin)
                .email(admin.getEmail())
                .nom(admin.getNom())
                .prenom(admin.getPrenom())
                .role(admin.getRole().name())
                .build();
    }

    @Override
    public AdminLoginResponse verifyTotp(TotpVerifyRequest request) {
        String email = validateTempToken(request.getTempToken());
        Admin admin = loadActiveAdmin(email);

        if (admin.getTotpSecret() == null || admin.getTotpSecret().isBlank()) {
            throw new UnauthorizedException("TOTP is not initialized for this admin account.");
        }

        int totpCode = parseTotpCode(request.getTotpCode());

        if (!totpUtil.validateCode(admin.getTotpSecret(), totpCode)) {
            throw new UnauthorizedException("Invalid TOTP code.");
        }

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

    @Override
    public QrCodeResponse getQrCode(QrCodeRequest request) {
        String email = validateTempToken(request.getTempToken());
        Admin admin = loadActiveAdmin(email);

        if (admin.getTotpSecret() == null || admin.getTotpSecret().isBlank()) {
            throw new UnauthorizedException("TOTP is not initialized for this admin account.");
        }

        String otpauthUrl = totpUtil.generateQrCodeUrl(
                admin.getTotpSecret(),
                admin.getEmail()
        );

        return QrCodeResponse.builder()
                .otpauthUrl(otpauthUrl)
                .totpSecret(admin.getTotpSecret())
                .build();
    }

    private Admin loadActiveAdmin(String rawEmail) {
        String normalizedEmail = normalizeEmail(rawEmail);

        Admin admin = adminRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Admin account not found."));

        if (admin.getStatut() == StatutUtilisateur.INACTIF) {
            throw new UnauthorizedException("Admin account is inactive.");
        }

        if (admin.getStatut() == StatutUtilisateur.SUSPENDED) {
            throw new UnauthorizedException("Admin account is suspended.");
        }

        return admin;
    }

    private String validateTempToken(String tempToken) {
        try {
            String email = normalizeEmail(jwtUtil.extractEmail(tempToken));

            if (!jwtUtil.isTokenValid(tempToken, email)) {
                throw new UnauthorizedException("Temporary token is invalid or expired.");
            }

            if (!jwtUtil.isTempToken(tempToken)) {
                throw new UnauthorizedException("Token is not allowed for this operation.");
            }

            return email;
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Temporary token is invalid or expired.");
        }
    }

    private int parseTotpCode(String rawCode) {
        if (rawCode == null || !rawCode.matches("\\d{6}")) {
            throw new BadRequestException("TOTP code must contain 6 digits.");
        }

        return Integer.parseInt(rawCode);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
