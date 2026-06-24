package pharmalink.app.features.approvisionnements.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.approvisionnements.dto.CreerDemandeApprovisionnementRequest;
import pharmalink.app.features.approvisionnements.dto.DemandeApprovisionnementResponse;
import pharmalink.app.features.approvisionnements.service.DemandeApprovisionnementService;

// Expose les endpoints de demande d'approvisionnement accessibles au patient connecté.
@RestController
@RequestMapping("/api/approvisionnements")
@RequiredArgsConstructor
public class DemandeApprovisionnementPatientController {

    private final DemandeApprovisionnementService demandeService;

    @PostMapping
    // Crée une nouvelle demande d'approvisionnement pour le patient connecté.
    public ResponseEntity<DemandeApprovisionnementResponse> creerDemande(
            @Valid @RequestBody CreerDemandeApprovisionnementRequest request) {
        DemandeApprovisionnementResponse response = demandeService.creerDemande(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    // Retourne toutes les demandes du patient connecté.
    public ResponseEntity<List<DemandeApprovisionnementResponse>> getMesDemandes() {
        return ResponseEntity.ok(demandeService.getMesDemandes());
    }

    @DeleteMapping("/{id}")
    // Annule une demande EN_ATTENTE appartenant au patient connecté.
    public ResponseEntity<Void> annulerDemande(@PathVariable Long id) {
        demandeService.annulerDemande(id);
        return ResponseEntity.noContent().build();
    }
}
