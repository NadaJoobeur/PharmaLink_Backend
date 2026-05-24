package pharmalink.app.features.pharmacy.assistants.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.pharmacy.assistants.dto.AssistantCreateRequest;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;
import pharmalink.app.features.pharmacy.assistants.dto.UpdateAssistantRequest;
import pharmalink.app.features.pharmacy.assistants.dto.UpdateAssistantStatusRequest;
import pharmalink.app.features.pharmacy.assistants.service.AssistantService;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;

import java.util.List;

@RestController
@RequestMapping("/api/pharmacien/assistants")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PHARMACIEN')")
// Expose les endpoints pharmacien de gestion des assistants de pharmacie.
public class AssistantController {

    private final AssistantService assistantService;

    @PostMapping
    // Cree ou reinvite un assistant pour la pharmacie du pharmacien connecte.
    public ResponseEntity<PharmacienActivationResponse> createAssistant(
            @Valid @RequestBody AssistantCreateRequest request,
            Authentication authentication
    ) {
        PharmacienActivationResponse response = assistantService.createAssistant(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    // Retourne la liste des assistants rattaches a la pharmacie courante.
    public ResponseEntity<List<AssistantResponse>> getAssistants(Authentication authentication) {
        return ResponseEntity.ok(
                assistantService.getAssistantsByPharmacien(authentication.getName())
        );
    }

    @PutMapping("/{assistantId}")
    // Met a jour les informations fonctionnelles d un assistant de la pharmacie courante.
    public ResponseEntity<AssistantResponse> updateAssistant(
            @PathVariable Long assistantId,
            @Valid @RequestBody UpdateAssistantRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                assistantService.updateAssistant(assistantId, request, authentication.getName())
        );
    }

    @DeleteMapping("/{assistantId}")
    // Supprime un assistant de la pharmacie courante.
    public ResponseEntity<MessageResponse> deleteAssistant(
            @PathVariable Long assistantId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                assistantService.deleteAssistant(assistantId, authentication.getName())
        );
    }

    @PatchMapping("/{assistantId}/status")
    // Met a jour le statut d'un assistant deja active de la pharmacie courante.
    public ResponseEntity<AssistantResponse> updateAssistantStatus(
            @PathVariable Long assistantId,
            @Valid @RequestBody UpdateAssistantStatusRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                assistantService.updateAssistantStatus(assistantId, request, authentication.getName())
        );
    }
}
