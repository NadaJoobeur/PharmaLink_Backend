package pharmalink.app.features.reclamations.service;

import java.util.List;
import pharmalink.app.features.reclamations.dto.CreerReclamationRequest;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;

// Declares reclamation operations for authenticated users.
public interface ReclamationService {

    /**
     * Creates a new reclamation for the authenticated sender.
     */
    ReclamationResponse create(CreerReclamationRequest request);

    /**
     * Returns reclamations visible to the authenticated sender.
     */
    List<ReclamationResponse> getCurrentUserReclamations();
}


