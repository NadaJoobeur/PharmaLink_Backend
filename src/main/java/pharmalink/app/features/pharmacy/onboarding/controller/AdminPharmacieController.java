package pharmalink.app.features.pharmacy.onboarding.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;
import pharmalink.app.features.pharmacy.onboarding.dto.RefusRequest;
import pharmalink.app.features.pharmacy.onboarding.dto.UpdatePharmacyStatusRequest;
import pharmalink.app.features.pharmacy.onboarding.service.AdminPharmacieService;
import pharmalink.app.features.pharmacy.onboarding.service.PharmacieDocumentContent;

import java.util.List;

// Expose les endpoints admin pour piloter l'onboarding et le statut des pharmacies.
@RestController
@RequestMapping("/api/admin/pharmacies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPharmacieController {

    private final AdminPharmacieService adminPharmacieService;

    // Retourne la liste complete des pharmacies a examiner cote admin.
    @GetMapping
    public ResponseEntity<List<PharmacieResponse>> getAllPharmacies() {
        return ResponseEntity.ok(adminPharmacieService.getAllPharmacies());
    }

    // Retourne le detail d'une pharmacie demandee par son identifiant.
    @GetMapping("/{id}")
    public ResponseEntity<PharmacieResponse> getPharmacyById(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.getPharmacyById(id));
    }

    // Retourne un document justificatif a afficher ou telecharger cote admin.
    @GetMapping("/{id}/documents/{type}")
    public ResponseEntity<Resource> getPharmacyDocument(
            @PathVariable Long id,
            @PathVariable String type
    ) {
        PharmacieDocumentContent documentContent = adminPharmacieService.getPharmacyDocument(id, type);

        return ResponseEntity.ok()
                .contentType(documentContent.mediaType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + documentContent.fileName() + "\""
                )
                .body(documentContent.resource());
    }

    // Valide une pharmacie en attente et declenche l'envoi du lien d'activation.
    @PutMapping("/{id}/valider")
    public ResponseEntity<PharmacieResponse> validatePharmacy(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.validatePharmacy(id));
    }

    // Refuse une pharmacie en attente avec le motif fourni par l'administrateur.
    @PutMapping("/{id}/refuser")
    public ResponseEntity<PharmacieResponse> rejectPharmacy(
            @PathVariable Long id,
            @Valid @RequestBody RefusRequest request
    ) {
        return ResponseEntity.ok(adminPharmacieService.rejectPharmacy(id, request.getMotif()));
    }

    // Met a jour le statut admin d une pharmacie active ou suspendue.
    @PutMapping("/{id}/status")
    public ResponseEntity<PharmacieResponse> updatePharmacyStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePharmacyStatusRequest request
    ) {
        return ResponseEntity.ok(
                adminPharmacieService.updatePharmacyStatus(id, request.statut())
        );
    }
}
