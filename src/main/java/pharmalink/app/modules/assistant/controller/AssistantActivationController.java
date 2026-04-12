package pharmalink.app.modules.assistant.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.modules.assistant.dto.AssistantSetPasswordRequest;
import pharmalink.app.modules.assistant.service.AssistantActivationService;
import pharmalink.app.modules.auth.dto.ActivationResponse;

@RestController
@RequestMapping("/api/auth/assistants")
@RequiredArgsConstructor
public class AssistantActivationController {

    private final AssistantActivationService assistantActivationService;

    @PostMapping("/activate")
    public ResponseEntity<ActivationResponse> activateAssistant(
            @Valid @RequestBody AssistantSetPasswordRequest request
    ) {
        // L'assistant finalise son compte après clic sur le lien.
        return ResponseEntity.ok(assistantActivationService.activateAssistant(request));
    }
}
