package pharmalink.app.features.pharmacyProfile.service;

import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.pharmacy.onboarding.dto.CompletePharmacyOnboardingRequest;
import pharmalink.app.features.pharmacyProfile.dto.PharmacyProfileResponse;
import pharmalink.app.features.pharmacyProfile.dto.UpdatePharmacyProfileRequest;

// Definit les cas d usage de lecture et mise a jour du profil pharmacie.
public interface PharmacyProfileService {

    // Charge le profil pharmacie a partir de l email du pharmacien connecte.
    PharmacyProfileResponse getCurrentPharmacyProfile(String pharmacienEmail);

    // Met a jour le profil pharmacie a partir de l email du pharmacien connecte.
    PharmacyProfileResponse updateCurrentPharmacyProfile(
            String pharmacienEmail,
            UpdatePharmacyProfileRequest request
    );

    // Met a jour un ou plusieurs documents justificatifs de la pharmacie courante.
    PharmacyProfileResponse uploadCurrentPharmacyDocuments(
            String pharmacienEmail,
            MultipartFile cnopt,
            MultipartFile autorisation
    );

    // Finalise l onboarding pharmacie avec les informations et documents obligatoires.
    PharmacyProfileResponse completeCurrentPharmacyOnboarding(
            String pharmacienEmail,
            CompletePharmacyOnboardingRequest request
    );
}
