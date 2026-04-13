package pharmalink.app.features.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.ForgotPasswordRequest;
import pharmalink.app.features.auth.dto.LoginRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.auth.dto.PatientRegisterRequest;
import pharmalink.app.features.auth.dto.ResetPasswordRequest;
import pharmalink.app.features.auth.service.AuthService;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacies.onboarding.service.PharmacienActivationService;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationRequest;

import org.springframework.web.servlet.view.RedirectView;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
// Expose les endpoints publics lies a la connexion et au cycle de vie du compte.
public class AuthController {

    private final AuthService authService;
    private final PharmacienActivationService activationService;

    // Cette mÃ©thode authentifie un utilisateur avec son email et son mot de passe.
    @PostMapping("/login")
// Authentifie un utilisateur standard et retourne la reponse adaptee.
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    // Cette méthode active le compte pharmacien Ã  partir du token reÃ§u par email.
    @PostMapping("/activate")
// Active le compte pharmacien a partir du token recu par email.
    public ResponseEntity<PharmacienActivationResponse> activate(
            @Valid @RequestBody PharmacienActivationRequest request) {

        return ResponseEntity.ok(activationService.activatePharmacien(request));
    }

    // POST /api/auth/patient/register
    @PostMapping("/patient/register")
// Cree un compte patient apres validation des informations saisies.
    public ResponseEntity<MessageResponse> registerPatient(
            @Valid @RequestBody PatientRegisterRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerPatient(request));
    }

    // GET /api/auth/verify-email?token=...
    @GetMapping("/verify-email")
// Finalise l'activation d'un compte a partir du token de verification.
    public ResponseEntity<MessageResponse> verifyEmail(
            @RequestParam("token") String token) {

        return ResponseEntity.ok(authService.verifyEmail(token));
    }

    // GET /api/auth/verify-email-redirect?token=... â†’ redirects to frontend
    @GetMapping("/verify-email-redirect")
// Redirige le navigateur vers la page frontend adaptee apres verification.
    public RedirectView verifyEmailRedirect(
            @RequestParam("token") String token) {
        try {
            authService.verifyEmail(token);
            // Redirect to frontend success page
            return new RedirectView("http://localhost:4200/auth/verify-success");
        } catch (Exception ex) {
            // Redirect to frontend error page with error message
            String errorMsg = ex.getMessage() != null ? ex.getMessage() : "Invalid verification token";
            try {
                String encodedError = java.net.URLEncoder.encode(errorMsg, "UTF-8");
                return new RedirectView("http://localhost:4200/auth/verify-error?error=" + encodedError);
            } catch (java.io.UnsupportedEncodingException e) {
                // Fallback if encoding fails
                return new RedirectView("http://localhost:4200/auth/verify-error?error=Verification failed");
            }
        }
    }

    // POST /api/auth/forgot-password
    @PostMapping("/forgot-password")
// Declenche l'envoi d'un lien de reinitialisation si le compte existe.
    public ResponseEntity<MessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    // POST /api/auth/reset-password
    @PostMapping("/reset-password")
// Applique le nouveau mot de passe quand le token de reset est valide.
    public ResponseEntity<MessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return ResponseEntity.ok(authService.resetPassword(request));
    }
}
