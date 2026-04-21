package pharmalink.app.features.systemRules.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.systemRules.dto.SystemRulesRequest;
import pharmalink.app.features.systemRules.dto.SystemRulesResponse;
import pharmalink.app.features.systemRules.service.SystemRulesService;

// Expose les endpoints admin de gestion des regles systeme.
@RestController
@RequestMapping("/api/admin/system-rules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SystemRulesController {

    private final SystemRulesService systemRulesService;

    @GetMapping
    // Retourne la configuration systeme actuellement appliquee.
    public ResponseEntity<SystemRulesResponse> getCurrentRules(Authentication authentication) {
        return ResponseEntity.ok(
                systemRulesService.getCurrentRules(authentication.getName())
        );
    }

    @PostMapping
    // Cree la configuration systeme initiale.
    public ResponseEntity<SystemRulesResponse> createRules(
            @Valid @RequestBody SystemRulesRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                systemRulesService.createRules(authentication.getName(), request)
        );
    }

    @PutMapping("/{id}")
    // Met a jour la configuration systeme ciblee.
    public ResponseEntity<SystemRulesResponse> updateRules(
            @PathVariable Long id,
            @Valid @RequestBody SystemRulesRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                systemRulesService.updateRules(authentication.getName(), id, request)
        );
    }
}
