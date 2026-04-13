package pharmalink.app.features.pharmacies.team.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacies.team.dto.AssistantSetPasswordRequest;
import pharmalink.app.features.pharmacies.team.service.AssistantActivationService;

@RestController
@RequestMapping("/api/auth/assistants")
@RequiredArgsConstructor
// Expose l'endpoint public d'activation du compte assistant.
public class AssistantActivationController {

    private final AssistantActivationService assistantActivationService;

    @PostMapping("/activate")
// Finalise l'activation d'un assistant apres clic sur son lien.
    public ResponseEntity<PharmacienActivationResponse> activateAssistant(
            @Valid @RequestBody AssistantSetPasswordRequest request
    ) {
        // L'assistant finalise son compte aprÃ¨s clic sur le lien.
        return ResponseEntity.ok(assistantActivationService.activateAssistant(request));
    }
}
