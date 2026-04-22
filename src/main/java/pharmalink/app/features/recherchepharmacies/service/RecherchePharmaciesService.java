package pharmalink.app.features.recherchepharmacies.service;

import java.util.List;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;

// Declares patient pharmacy search operations.
public interface RecherchePharmaciesService {

    /**
     * Searches pharmacies around patient coordinates with optional stock filters.
     */
    List<RecherchePharmaciesResponse> search(
            Double radiusKm,
            Boolean onlyOpen,
            List<String> medicationIds,
            Double patientLatitude,
            Double patientLongitude
    );
}


