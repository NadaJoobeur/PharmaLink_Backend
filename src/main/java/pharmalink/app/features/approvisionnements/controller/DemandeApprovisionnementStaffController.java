package pharmalink.app.features.approvisionnements.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.approvisionnements.dto.DemandeApprovisionnementResponse;
import pharmalink.app.features.approvisionnements.dto.TraiterDemandeApprovisionnementRequest;
import pharmalink.app.features.approvisionnements.service.ApprovisionnementOrdonnanceContent;
import pharmalink.app.features.approvisionnements.service.DemandeApprovisionnementService;

@RestController
@RequestMapping("/api/staff/approvisionnements")
@RequiredArgsConstructor
// Exposes staff endpoints for pharmacy supply requests.
public class DemandeApprovisionnementStaffController {

    private final DemandeApprovisionnementService demandeService;

    @GetMapping
    public ResponseEntity<List<DemandeApprovisionnementResponse>> getDemandesPharmacien() {
        return ResponseEntity.ok(demandeService.getDemandesPharmacien());
    }

    @GetMapping("/{id}/ordonnance")
    public ResponseEntity<Resource> getOrdonnance(@PathVariable Long id) {
        ApprovisionnementOrdonnanceContent ordonnanceContent = demandeService.getOrdonnanceImage(id);

        return ResponseEntity.ok()
                .contentType(ordonnanceContent.mediaType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + ordonnanceContent.fileName() + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(ordonnanceContent.resource());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerDemande(@PathVariable Long id) {
        demandeService.supprimerDemande(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DemandeApprovisionnementResponse> traiterDemande(
            @PathVariable Long id,
            @Valid @RequestBody TraiterDemandeApprovisionnementRequest request) {
        DemandeApprovisionnementResponse response = demandeService.traiterDemande(id, request);
        return ResponseEntity.ok(response);
    }
}