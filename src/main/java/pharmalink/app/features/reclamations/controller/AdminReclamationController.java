package pharmalink.app.features.reclamations.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.dto.TraiterReclamationRequest;
import pharmalink.app.features.reclamations.service.ReclamationService;

@RestController
@RequestMapping("/api/admin/reclamations")
@RequiredArgsConstructor
// Exposes database-backed reclamation management endpoints for administrators.
public class AdminReclamationController {

    private final ReclamationService reclamationService;

    @GetMapping
    public ResponseEntity<List<ReclamationResponse>> getAllReclamations() {
        return ResponseEntity.ok(reclamationService.getAllReclamationsForAdmin());
    }

    @PatchMapping("/{id}/response")
    public ResponseEntity<ReclamationResponse> respondToReclamation(
            @PathVariable Long id,
            @Valid @RequestBody TraiterReclamationRequest request
    ) {
        return ResponseEntity.ok(reclamationService.respondToReclamation(id, request));
    }
}
