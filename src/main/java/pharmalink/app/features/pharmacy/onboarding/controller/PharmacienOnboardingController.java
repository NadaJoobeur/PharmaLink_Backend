package pharmalink.app.features.pharmacy.onboarding.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.pharmacy.onboarding.dto.CompletePharmacyOnboardingRequest;
import pharmalink.app.features.pharmacyProfile.dto.PharmacyProfileResponse;
import pharmalink.app.features.pharmacyProfile.service.PharmacyProfileService;

@RestController
@RequestMapping("/api/pharmacien/onboarding")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PHARMACIEN')")
// Expose la completion bloquante du premier acces pharmacien.
public class PharmacienOnboardingController {

    private final PharmacyProfileService pharmacyProfileService;

    @PostMapping(
            value = "/complete",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    // Finalise les informations et documents obligatoires de la pharmacie rattachee.
    public ResponseEntity<PharmacyProfileResponse> completeOnboarding(
            @Valid @ModelAttribute CompletePharmacyOnboardingRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                pharmacyProfileService.completeCurrentPharmacyOnboarding(authentication.getName(), request)
        );
    }
}
