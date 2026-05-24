package pharmalink.app.features.recherchepharmacies.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.dto.ScanRecherchePharmaciesRequest;
import pharmalink.app.features.recherchepharmacies.service.ScanRecherchePharmaciesService;

@RestController
@RequestMapping("/api/patient/pharmacies")
@RequiredArgsConstructor
// Ce controller expose la recherche pharmacies issue du scan.
public class PatientScanRecherchePharmaciesController {

    private final ScanRecherchePharmaciesService scanRecherchePharmaciesService;

    @PostMapping("/search-from-scan")
    // Cette methode lance la recherche pharmacies a partir des libelles du scan.
    public ResponseEntity<List<RecherchePharmaciesResponse>> searchFromScan(
            @RequestBody ScanRecherchePharmaciesRequest request
    ) {
        return ResponseEntity.ok(scanRecherchePharmaciesService.searchFromScan(request));
    }
}