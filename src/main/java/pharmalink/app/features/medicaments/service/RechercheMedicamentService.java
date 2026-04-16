package pharmalink.app.features.medicaments.service;

import java.util.List;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;

// Declares medication search operations exposed to patient controllers.
public interface RechercheMedicamentService {

    /**
     * Searches medications by optional free text and filter criteria.
     */
    List<RechercheMedicamentResponse> search(
            String query,
            FormeMedicament form,
            String dosageAmount,
            String dosageUnit
    );
}


