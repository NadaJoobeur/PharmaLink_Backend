package pharmalink.app.modules.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.modules.auth.dto.ActivationRequest;
import pharmalink.app.modules.auth.dto.ActivationResponse;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.service.ActivationService;
import pharmalink.app.modules.auth.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final ActivationService activationService;

    // Cette méthode authentifie un utilisateur avec son email et son mot de passe.
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    // Cette méthode active le compte pharmacien à partir du token reçu par email.
    @PostMapping("/activate")
    public ResponseEntity<ActivationResponse> activate(
            @Valid @RequestBody ActivationRequest request) {

        return ResponseEntity.ok(activationService.activatePharmacien(request));
    }
}
