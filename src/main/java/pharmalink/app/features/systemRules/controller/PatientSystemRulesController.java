package pharmalink.app.features.systemRules.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.systemRules.dto.SystemRulesResponse;
import pharmalink.app.features.systemRules.service.SystemRulesService;

// Expose les regles systeme au frontend patient.
@RestController
@RequestMapping("/api/patient/system-rules")
@RequiredArgsConstructor
public class PatientSystemRulesController {

    private final SystemRulesService systemRulesService;

    @GetMapping
    // Retourne la configuration systeme actuellement appliquee pour le patient.
    public ResponseEntity<SystemRulesResponse> getCurrentRules() {
        return ResponseEntity.ok(systemRulesService.getCurrentRulesForPatient());
    }
}
