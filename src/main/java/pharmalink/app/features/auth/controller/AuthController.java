package pharmalink.app.features.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.auth.config.AuthProperties;
import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.CurrentUserResponse;
import pharmalink.app.features.auth.dto.ForgotPasswordRequest;
import pharmalink.app.features.auth.dto.LoginRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.auth.dto.PatientRegisterRequest;
import pharmalink.app.features.auth.dto.ResetPasswordRequest;
import pharmalink.app.features.auth.service.AuthService;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacy.onboarding.service.PharmacienActivationService;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationRequest;

import org.springframework.web.servlet.view.RedirectView;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
// Expose les endpoints publics et proteges lies a l'authentification.
public class AuthController {

    private final AuthService authService;
    private final PharmacienActivationService activationService;
    private final AuthProperties authProperties;

    @PostMapping("/login")
    // Authentifie un utilisateur standard et retourne la reponse adaptee.
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    // Retourne les informations du compte actuellement connecte.
    public ResponseEntity<CurrentUserResponse> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
    }

    @PostMapping("/logout")
    // Retourne une reponse simple de deconnexion.
    public ResponseEntity<MessageResponse> logout() {
        return ResponseEntity.ok(authService.logout());
    }

    @PostMapping("/activate")
    // Active le compte pharmacien a partir du token recu par email.
    public ResponseEntity<PharmacienActivationResponse> activate(
            @Valid @RequestBody PharmacienActivationRequest request) {

        return ResponseEntity.ok(activationService.activatePharmacien(request));
    }

    @PostMapping("/patient/register")
    // Cree un compte patient apres validation des informations saisies.
    public ResponseEntity<MessageResponse> registerPatient(
            @Valid @RequestBody PatientRegisterRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerPatient(request));
    }

    @GetMapping("/verify-email")
    // Finalise l'activation d'un compte a partir du token de verification.
    public ResponseEntity<MessageResponse> verifyEmail(
            @RequestParam("token") String token) {

        return ResponseEntity.ok(authService.verifyEmail(token));
    }

    @GetMapping("/verify-email-redirect")
    // Redirige le navigateur vers la page frontend adaptee apres verification.
    public RedirectView verifyEmailRedirect(
            @RequestParam("token") String token) {
        try {
            authService.verifyEmail(token);
            return new RedirectView(authProperties.getFrontendVerifySuccessUrl());
        } catch (Exception ex) {
            String errorMsg = ex.getMessage() != null ? ex.getMessage() : "Invalid verification token";
            try {
                String encodedError = java.net.URLEncoder.encode(errorMsg, "UTF-8");
                return new RedirectView(authProperties.getFrontendVerifyErrorUrl() + "?error=" + encodedError);
            } catch (java.io.UnsupportedEncodingException e) {
                return new RedirectView(authProperties.getFrontendVerifyErrorUrl() + "?error=Verification failed");
            }
        }
    }

    @PostMapping("/forgot-password")
    // Declenche l'envoi d'un lien de reinitialisation si le compte existe.
    public ResponseEntity<MessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    @PostMapping("/reset-password")
    // Applique le nouveau mot de passe quand le token de reset est valide.
    public ResponseEntity<MessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return ResponseEntity.ok(authService.resetPassword(request));
    }
}