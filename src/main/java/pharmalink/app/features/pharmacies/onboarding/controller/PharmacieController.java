package pharmalink.app.features.pharmacies.onboarding.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ModelAttribute;

import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieRegisterRequest;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieResponse;
import pharmalink.app.features.pharmacies.onboarding.service.PharmacieService;

@RestController
@RequestMapping("/api/pharmacie")
@RequiredArgsConstructor
// Expose l'endpoint public de soumission d'une demande pharmacie.
public class PharmacieController {

    private final PharmacieService pharmacieService;

    // POST /api/pharmacie/register
    @PostMapping(
            value = "/register",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
// Enregistre une nouvelle demande pharmacie et ses pieces justificatives.
    public ResponseEntity<PharmacieResponse> register(
            @Valid @ModelAttribute PharmacieRegisterRequest request) {

        PharmacieResponse response = pharmacieService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
