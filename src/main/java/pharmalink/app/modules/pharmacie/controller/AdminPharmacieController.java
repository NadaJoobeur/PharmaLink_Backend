package pharmalink.app.modules.pharmacie.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.modules.admin.service.AdminPharmacieService;
import pharmalink.app.modules.admin.service.PharmacieDocumentContent;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pharmacies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPharmacieController {

    private final AdminPharmacieService adminPharmacieService;

    @GetMapping
    public ResponseEntity<List<PharmacieResponse>> getAllPharmacies() {
        return ResponseEntity.ok(adminPharmacieService.getAllPharmacies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PharmacieResponse> getPharmacyById(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.getPharmacyById(id));
    }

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

    @PutMapping("/{id}/valider")
    public ResponseEntity<PharmacieResponse> validatePharmacy(@PathVariable Long id) {
        return ResponseEntity.ok(adminPharmacieService.validatePharmacy(id));
    }
}
