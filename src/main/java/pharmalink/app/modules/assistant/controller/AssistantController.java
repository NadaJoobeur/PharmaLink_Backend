package pharmalink.app.modules.assistant.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.modules.assistant.dto.AssistantCreateRequest;
import pharmalink.app.modules.assistant.dto.AssistantResponse;
import pharmalink.app.modules.assistant.service.AssistantService;
import pharmalink.app.modules.auth.dto.ActivationResponse;

import java.util.List;

@RestController
@RequestMapping("/api/pharmacien/assistants")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PHARMACIEN')")
public class AssistantController {

    private final AssistantService assistantService;

    @PostMapping
    public ResponseEntity<ActivationResponse> createAssistant(
            @Valid @RequestBody AssistantCreateRequest request,
            Authentication authentication
    ) {
        // Le pharmacien connecté déclenche l'envoi du lien d'activation.
        ActivationResponse response = assistantService.createAssistant(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AssistantResponse>> getAssistants(Authentication authentication) {
        // Retourne la liste des assistants réellement activés de la pharmacie connectée.
        return ResponseEntity.ok(
                assistantService.getAssistantsByPharmacien(authentication.getName())
        );
    }
}
