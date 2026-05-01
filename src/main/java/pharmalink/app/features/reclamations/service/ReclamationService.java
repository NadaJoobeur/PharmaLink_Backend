package pharmalink.app.features.reclamations.service;

import java.util.List;
import pharmalink.app.features.reclamations.dto.CreerReclamationRequest;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.dto.TraiterReclamationRequest;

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

    /**
     * Returns all reclamations for admin management views.
     */
    List<ReclamationResponse> getAllReclamationsForAdmin();

    /**
     * Applies an admin response and updates reclamation status.
     */
    ReclamationResponse respondToReclamation(Long reclamationId, TraiterReclamationRequest request);

    /**
     * Returns one reclamation by ID — accessible only by its sender.
     */
    ReclamationResponse getById(Long id);
    /**
     * Deletes one reclamation belonging to the authenticated sender.
     */
    void deleteCurrentUserReclamation(Long id);

}


