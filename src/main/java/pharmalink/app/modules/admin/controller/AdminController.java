package pharmalink.app.modules.admin.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.modules.admin.dto.AdminLoginRequest;
import pharmalink.app.modules.admin.dto.AdminLoginResponse;
import pharmalink.app.modules.admin.dto.TotpVerifyRequest;
import pharmalink.app.modules.admin.dto.QrCodeRequest;
import pharmalink.app.modules.admin.dto.QrCodeResponse;
import pharmalink.app.modules.admin.service.AdminService;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // POST /api/admin/login — étape 1
    @PostMapping("/login")
    public ResponseEntity<AdminLoginResponse> login(
            @Valid @RequestBody AdminLoginRequest request) {
        return ResponseEntity.ok(adminService.login(request));
    }

    // POST /api/admin/verify-totp — étape 2
    @PostMapping("/verify-totp")
    public ResponseEntity<AdminLoginResponse> verifyTotp(
            @Valid @RequestBody TotpVerifyRequest request) {
        return ResponseEntity.ok(adminService.verifyTotp(request));
    }

    // POST /api/admin/qr-code — setup initial TOTP
    @PostMapping("/qr-code")
    public ResponseEntity<QrCodeResponse> getQrCode(
            @RequestBody QrCodeRequest request) {
        return ResponseEntity.ok(adminService.getQrCode(request));
    }
}