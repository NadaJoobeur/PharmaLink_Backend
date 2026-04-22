package pharmalink.app.features.profil.service;

import pharmalink.app.features.profil.dto.MettreAJourPositionPatientRequest;
import pharmalink.app.features.profil.dto.ProfilPatientResponse;
import pharmalink.app.features.profil.dto.MettreAJourProfilPatientRequest;

// Declares patient profile read and update use cases.
public interface ProfilPatientService {

    /**
     * Returns profile details for the authenticated patient.
     */
    ProfilPatientResponse getProfile();

    /**
     * Updates profile details for the authenticated patient.
     */
    ProfilPatientResponse updateProfile(MettreAJourProfilPatientRequest request);

    /**
     * Updates saved patient location coordinates.
     */
    ProfilPatientResponse updateLocation(MettreAJourPositionPatientRequest request);
}


