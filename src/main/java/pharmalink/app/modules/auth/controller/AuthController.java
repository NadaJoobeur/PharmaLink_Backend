package pharmalink.app.modules.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.dto.ForgotPasswordRequest;
import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.dto.MessageResponse;
import pharmalink.app.modules.auth.dto.PatientRegisterRequest;
import pharmalink.app.modules.auth.dto.ResetPasswordRequest;
import pharmalink.app.modules.auth.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // POST /api/auth/login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    // POST /api/auth/patient/register
    @PostMapping("/patient/register")
    public ResponseEntity<MessageResponse> registerPatient(
            @Valid @RequestBody PatientRegisterRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerPatient(request));
    }

    // GET /api/auth/verify-email?token=...
    @GetMapping("/verify-email")
    public ResponseEntity<MessageResponse> verifyEmail(
            @RequestParam("token") String token) {

        return ResponseEntity.ok(authService.verifyEmail(token));
    }

    // GET /api/auth/verify-email-redirect?token=... → redirects to frontend
    @GetMapping("/verify-email-redirect")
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
    public ResponseEntity<MessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    // POST /api/auth/reset-password
    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return ResponseEntity.ok(authService.resetPassword(request));
    }
}


