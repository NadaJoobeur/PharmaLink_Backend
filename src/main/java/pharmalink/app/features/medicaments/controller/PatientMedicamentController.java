package pharmalink.app.features.medicaments.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;
import pharmalink.app.features.medicaments.service.RechercheMedicamentService;

@RestController
@RequestMapping("/api/patient/medications")
@RequiredArgsConstructor
// Exposes patient medication search API endpoints.
public class PatientMedicamentController {

    private final RechercheMedicamentService medicationSearchService;

    @GetMapping("/search")
// Searches medications using the frontend query contract.
    public ResponseEntity<List<RechercheMedicamentResponse>> searchMedicaments(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) FormeMedicament form,
            @RequestParam(required = false) String dosageAmount,
            @RequestParam(defaultValue = "mg") String dosageUnit
    ) {
        List<RechercheMedicamentResponse> response = medicationSearchService.search(
                query,
                form,
                dosageAmount,
                dosageUnit
        );

        return ResponseEntity.ok(response);
    }
}


