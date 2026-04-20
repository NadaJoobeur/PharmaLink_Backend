package pharmalink.app.features.pharmacy.onboarding.dto;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.pharmacyProfile.dto.UpdatePharmacyProfileRequest;

@Getter
@Setter
// Transporte les champs et documents de completion du premier acces pharmacien.
public class CompletePharmacyOnboardingRequest extends UpdatePharmacyProfileRequest {

    private MultipartFile cnopt;

    private MultipartFile autorisation;
}
