package pharmalink.app.features.medicaments.service;

import java.util.List;

import pharmalink.app.features.medicaments.dto.AdminMedicamentResponse;
import pharmalink.app.features.medicaments.dto.AdminMedicamentStockStatus;

// Contrat de consultation admin des medicaments en stock.
public interface AdminMedicamentService {

    List<AdminMedicamentResponse> getMedicaments(
            String search,
            AdminMedicamentStockStatus status,
            Long pharmacieId
    );
}
