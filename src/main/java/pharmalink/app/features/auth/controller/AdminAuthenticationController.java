package pharmalink.app.features.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.auth.dto.AdminLoginRequest;
import pharmalink.app.features.auth.dto.AdminLoginResponse;
import pharmalink.app.features.auth.dto.QrCodeRequest;
import pharmalink.app.features.auth.dto.QrCodeResponse;
import pharmalink.app.features.auth.dto.TotpVerifyRequest;
import pharmalink.app.features.auth.service.AdminAuthenticationService;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
// Expose les endpoints publics du login admin en deux etapes avec TOTP.
public class AdminAuthenticationController {

    private final AdminAuthenticationService adminService;

    // POST /api/admin/login â€” Ã©tape 1
    @PostMapping("/login")
// Verifie les identifiants admin puis retourne un token temporaire.
    public ResponseEntity<AdminLoginResponse> login(
            @Valid @RequestBody AdminLoginRequest request) {
        return ResponseEntity.ok(adminService.login(request));
    }

    // POST /api/admin/verify-totp â€” Ã©tape 2
    @PostMapping("/verify-totp")
// Valide le code TOTP et retourne le token final admin.
    public ResponseEntity<AdminLoginResponse> verifyTotp(
            @Valid @RequestBody TotpVerifyRequest request) {
        return ResponseEntity.ok(adminService.verifyTotp(request));
    }

    // POST /api/admin/qr-code â€” setup initial TOTP
    @PostMapping("/qr-code")
// Retourne les informations necessaires au setup du TOTP admin.
    public ResponseEntity<QrCodeResponse> getQrCode(
            @RequestBody QrCodeRequest request) {
        return ResponseEntity.ok(adminService.getQrCode(request));
    }
}
