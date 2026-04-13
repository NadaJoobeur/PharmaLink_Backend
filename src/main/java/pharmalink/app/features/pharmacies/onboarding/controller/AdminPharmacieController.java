package pharmalink.app.features.pharmacies.onboarding.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieResponse;
import pharmalink.app.features.pharmacies.onboarding.dto.RefusRequest;
import pharmalink.app.features.pharmacies.onboarding.service.AdminPharmacieService;
import pharmalink.app.features.pharmacies.onboarding.service.PharmacieDocumentContent;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pharmacies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
// Expose les endpoints admin pour piloter l'onboarding des pharmacies.
public class AdminPharmacieController {

    private final AdminPharmacieService adminPharmacieService;

    // Cette mÃ©thode retourne toutes les pharmacies pour l'Ã©cran d'administration.
    @GetMapping
// Retourne la liste complete des pharmacies a examiner cote admin.
    public ResponseEntity<List<PharmacieResponse>> getAllPharmacies() {
        return ResponseEntity.ok(adminPharmacieService.getAllPharmacies());
    }

    // Cette mÃ©thode retourne le dÃ©tail d'une pharmacie par son identifiant.
    @GetMapping("/{id}")
// Retourne le detail d'une pharmacie demandee par son identifiant.
    public ResponseEntity<PharmacieResponse> getPharmacyById(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.getPharmacyById(id));
    }

    // Cette mÃ©thode retourne un document justificatif Ã  afficher cÃ´tÃ© admin.
    @GetMapping("/{id}/documents/{type}")
// Retourne un document justificatif a afficher ou telecharger cote admin.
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

    // Cette mÃ©thode valide une pharmacie et dÃ©clenche l'envoi du lien d'activation.
    @PutMapping("/{id}/valider")
// Valide une pharmacie en attente et declenche l'envoi du lien d'activation.
    public ResponseEntity<PharmacieResponse> validatePharmacy(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.validatePharmacy(id));
    }

    // Cette mÃ©thode refuse une pharmacie en utilisant le motif envoyÃ© par l'admin.
    @PutMapping("/{id}/refuser")
// Refuse une pharmacie en attente avec le motif fourni par l'administrateur.
    public ResponseEntity<PharmacieResponse> rejectPharmacy(
            @PathVariable Long id,
            @Valid @RequestBody RefusRequest request
    ) {
        return ResponseEntity.ok(adminPharmacieService.rejectPharmacy(id, request.getMotif()));
    }
}
