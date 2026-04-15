package pharmalink.app.features.pharmacyProfile.service;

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
}
