package pharmalink.app.features.recherchepharmacies.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.service.RecherchePharmaciesService;

@RestController
@RequestMapping("/api/patient/pharmacies")
@RequiredArgsConstructor
// Exposes patient pharmacy search endpoint.
public class PatientRecherchePharmaciesController {

    private final RecherchePharmaciesService pharmacySearchService;

    @GetMapping("/search")
// Searches pharmacies by radius, opening state and medication availability.
    public ResponseEntity<List<RecherchePharmaciesResponse>> searchPharmacies(
            @RequestParam(defaultValue = "5") Double radiusKm,
            @RequestParam(defaultValue = "false") Boolean onlyOpen,
            @RequestParam(required = false) List<String> medicationIds,
            @RequestParam Double patientLatitude,
            @RequestParam Double patientLongitude
    ) {
        List<RecherchePharmaciesResponse> response = pharmacySearchService.search(
                radiusKm,
                onlyOpen,
                medicationIds,
                patientLatitude,
                patientLongitude
        );

        return ResponseEntity.ok(response);
    }
}


