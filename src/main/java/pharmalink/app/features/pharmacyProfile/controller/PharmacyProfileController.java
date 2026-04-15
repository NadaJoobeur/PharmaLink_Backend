package pharmalink.app.features.pharmacyProfile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pharmalink.app.features.pharmacyProfile.dto.PharmacyProfileResponse;
import pharmalink.app.features.pharmacyProfile.dto.UpdatePharmacyProfileRequest;
import pharmalink.app.features.pharmacyProfile.service.PharmacyProfileService;

@RestController
@RequestMapping("/api/pharmacien/profile/pharmacy")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PHARMACIEN')")
// Expose les endpoints de lecture et mise a jour du profil pharmacie.
public class PharmacyProfileController {

    private final PharmacyProfileService pharmacyProfileService;

    @GetMapping
    // Retourne les informations de la pharmacie du pharmacien connecte.
    public ResponseEntity<PharmacyProfileResponse> getCurrentPharmacyProfile(Authentication authentication) {
        return ResponseEntity.ok(
                pharmacyProfileService.getCurrentPharmacyProfile(authentication.getName())
        );
    }

    @PutMapping
    // Met a jour les informations de la pharmacie du pharmacien connecte.
    public ResponseEntity<PharmacyProfileResponse> updateCurrentPharmacyProfile(
            @Valid @RequestBody UpdatePharmacyProfileRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                pharmacyProfileService.updateCurrentPharmacyProfile(authentication.getName(), request)
        );
    }
}
