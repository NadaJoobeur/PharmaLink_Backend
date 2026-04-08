package pharmalink.app.modules.pharmacie.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.modules.admin.service.AdminPharmacieService;
import pharmalink.app.modules.admin.service.PharmacieDocumentContent;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;
import pharmalink.app.modules.pharmacie.dto.RefusRequest;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pharmacies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPharmacieController {

    private final AdminPharmacieService adminPharmacieService;

    // Cette méthode retourne toutes les pharmacies pour l'écran d'administration.
    @GetMapping
    public ResponseEntity<List<PharmacieResponse>> getAllPharmacies() {
        return ResponseEntity.ok(adminPharmacieService.getAllPharmacies());
    }

    // Cette méthode retourne le détail d'une pharmacie par son identifiant.
    @GetMapping("/{id}")
    public ResponseEntity<PharmacieResponse> getPharmacyById(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.getPharmacyById(id));
    }

    // Cette méthode retourne un document justificatif à afficher côté admin.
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

    // Cette méthode valide une pharmacie et déclenche l'envoi du lien d'activation.
    @PutMapping("/{id}/valider")
    public ResponseEntity<PharmacieResponse> validatePharmacy(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.validatePharmacy(id));
    }

    // Cette méthode refuse une pharmacie en utilisant le motif envoyé par l'admin.
    @PutMapping("/{id}/refuser")
    public ResponseEntity<PharmacieResponse> rejectPharmacy(
            @PathVariable Long id,
            @Valid @RequestBody RefusRequest request
    ) {
        return ResponseEntity.ok(adminPharmacieService.rejectPharmacy(id, request.getMotif()));
    }
}
