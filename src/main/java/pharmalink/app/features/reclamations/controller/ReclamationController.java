package pharmalink.app.features.reclamations.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.reclamations.dto.CreerReclamationRequest;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.service.ReclamationService;

@RestController
@RequestMapping("/api/reclamations")
@RequiredArgsConstructor
// Exposes reclamation create/list endpoints for authenticated users.
public class ReclamationController {

    private final ReclamationService reclamationService;

    @PostMapping
// Creates a reclamation based on frontend request contract.
    public ResponseEntity<ReclamationResponse> create(@Valid @RequestBody CreerReclamationRequest request) {
        ReclamationResponse response = reclamationService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
// Returns reclamations for the currently authenticated sender.
    public ResponseEntity<List<ReclamationResponse>> getCurrentUserReclamations() {
        return ResponseEntity.ok(reclamationService.getCurrentUserReclamations());
    }

    @GetMapping("/{id}")
// Returns one reclamation by ID — only accessible by its sender.
    public ResponseEntity<ReclamationResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(reclamationService.getById(id));
    }
}


